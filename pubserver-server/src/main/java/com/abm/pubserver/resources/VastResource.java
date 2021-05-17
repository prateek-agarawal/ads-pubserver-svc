package com.abm.pubserver.resources;

import com.abm.mediation.cache.BidCache;
import com.abm.mediation.model.BidCacheKey;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.exception.ValidationException;
import com.abm.pubserver.meters.PubServerMeterApi;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.meters.GenericMeterCache;
import com.abm.pubserver.meters.NetworkAndApp;
import com.abm.mediation.model.Bid;
import com.abm.mediation.model.BidExtValue;
import com.abm.pubserver.bridgesvc.EventTrackingRequest;
import com.abm.pubserver.model.vast.Ad;
import com.abm.pubserver.model.vast.VAST;
import com.abm.pubserver.model.vast.Wrapper;
import com.abm.pubserver.model.vast.enums.AdSystemType;
import com.abm.pubserver.model.vast.enums.VastRequestStatus;
import com.king.constants.EventType;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.pflight.core.util.TimeProvider;
import com.sun.xml.internal.bind.marshaller.CharacterEscapeHandler;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.abm.pubserver.constants.Constants.ADM;
import static com.abm.pubserver.constants.Constants.INTERNAL_MARSHALLING_ERROR;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR_OTHER;
import static com.abm.pubserver.constants.Constants.NETWORK_VAST_NOT_APPLICABLE;
import static com.abm.pubserver.constants.Constants.NO_ADM_FOUND;
import static com.abm.pubserver.constants.Constants.NO_BID_FOUND;
import static com.abm.pubserver.constants.Constants.TAG_ADM_HAS_VAST;
import static com.abm.pubserver.constants.Constants.VAST_API_METER_NAME;
import static com.abm.pubserver.constants.Constants.VAST_TAG_URI;
import static com.abm.pubserver.constants.Constants.INTERNAL_TIMEOUT_ERROR;

@Path("/v1/vast")
@Produces(MediaType.APPLICATION_XML)
@XmlAccessorType(XmlAccessType.FIELD)
public class VastResource {
    private static final Logger LOGGER = LoggerFactory.getLogger(VastResource.class);

    private static final Pattern PATTERN = Pattern.compile("(\\$\\{(.*?)\\})");
    private BidCache bidCache;
    private CacheFacade cacheFacade;
    private PubServerEventTracker trackingManager;
    private TimeProvider timeProvider;

    private Counter apiRequestCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastSuccessResponseCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastFailedResponseCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastProcessingTimeoutOutliers;
    private Sampler vastCallProcessingTime;
    private PubServerMeterApi meterApi;
    private static final NetworkAndApp NO_BID_FOUND_KEY = new NetworkAndApp(-1, -1);
    private static final NetworkAndApp INTERNAL_RUNTIME_ERROR_OTHER_KEY = new NetworkAndApp(-2, -2);

    private static final String iAbEmptyVastResponse = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
            "<VAST version=\"4.2\" xsi:schemaLocation=\"vast.xsd\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">\n" +
            "     <Error></Error>\n" +
            "</VAST>";

    private static JAXBContext jaxbContext;

    private static final long  vastProcessingOutlierTimeout = 3000; // Vast processiong timeout (in ms) for outlier counting. TODO move as config

    static {
        try {
            jaxbContext = JAXBContext.newInstance(VAST.class);
        } catch (JAXBException e) {
            LOGGER.error("Error creating JAXBContext");
        }
    }

    @Inject
    public VastResource(BidCache bidCache, CacheFacade cacheFacade,
                        PubServerMeterApi pubServerMeterApi, TimeProvider timeProvider,
                        PubServerEventTracker trackingManager) {
        this.meterApi = pubServerMeterApi;
        this.bidCache = bidCache;
        this.cacheFacade = cacheFacade;
        this.trackingManager = trackingManager;
        this.timeProvider = timeProvider;
        this.apiRequestCount = pubServerMeterApi.apiRequestCount(VAST_API_METER_NAME);
        this.vastSuccessResponseCount = new GenericMeterCache<>();
        this.vastFailedResponseCount = new GenericMeterCache<>();
        this.vastProcessingTimeoutOutliers = new GenericMeterCache<>();
        this.vastCallProcessingTime = pubServerMeterApi.vastCallProcessingTime();
    }

    @GET
    public CompletableFuture<String> getVast(@QueryParam("adtagurid") String vastAdTagUrid) {

        apiRequestCount.incr();

        long vastCallStart = timeProvider.getCurrentTimeNanos();

        BidCacheKey bidCacheKey = new BidCacheKey(vastAdTagUrid);

        CompletableFuture<Bid> cachedBid = bidCache.getBid(bidCacheKey);

        return cachedBid.thenApplyAsync(bid -> {
            String xml = constructEmptyVast();
            int status = VastRequestStatus.SUCCESS.code;

            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                vastFailedResponseCount.getMeter(NO_BID_FOUND_KEY, () -> meterApi.vastFailedResponseCount(-1, -1, NO_BID_FOUND))
                        .incr();
                return xml;
            }
            debug("For adTagUrid {}, received bid {}, ", vastAdTagUrid, bid);

            boolean admHasVast = Optional.ofNullable(bid.getExt().get(TAG_ADM_HAS_VAST))
                    .map(BidExtValue::getValue)
                    .map(Boolean::parseBoolean)
                    .orElse(false);

            Integer publisherAppId = bid.getPublisherAppId();
            long abmUserId = bid.getAbmUserId();
            Integer networkId = bid.getNetworkId();

            try {
                NetworkResult network = cacheFacade.getNetworkById(networkId);

                if (!isNetworkVastApplicable(network.getName())) { // !(amazon,verizon)
                    LOGGER.error("For abmUserId={}, networkId={}, Vast requested for Invalid network ", abmUserId, networkId);
                    vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId), () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, NETWORK_VAST_NOT_APPLICABLE))
                            .incr();
                    return xml;
                }

                if (admHasVast) { //Verizon: if adm key has VAST, return VAST as it is
                    String adm = null;
                    if (bid.getExt().get(ADM) != null) {
                        adm = bid.getExt().get(ADM).getValue();
                        debug("For abmUserId={}, adTagUrid={}, networkId={}, received adm={}, ", abmUserId, vastAdTagUrid, networkId, adm);
                    }
                    if (adm == null || adm.length() == 0) {
                        LOGGER.warn("No ADM due to developer error");
                        vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                                () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND))
                                .incr();
                        status = VastRequestStatus.FAIL.code;
                    } else {
                        xml = adm;
                        vastSuccessResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                                () -> meterApi.vastSuccessResponseCount(networkId, publisherAppId))
                                .incr();
                    }
                } else { // amazon
                    //NetworkResult network = unifiedCache.getNetworkById(networkId);
                    VAST vast = buildVast(vastAdTagUrid, bid, network.getExt());

                    xml = marshal(vast, publisherAppId, networkId);

                    if (xml.length() == 0) {
                        status = VastRequestStatus.FAIL.code;
                        xml = constructEmptyVast();
                    }
                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug("For abmUserId={}, adTagUrid={}, networkId={}, call returned Vast={}, ", abmUserId, vastAdTagUrid, networkId, vast);
                    }
                }
                vastCallProcessingTime.sample(timeProvider.getCurrentTimeNanos() - vastCallStart);
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millsecs
                vastCallProcessingTime.sample(vastCallEnd);
                if (vastCallEnd > vastProcessingOutlierTimeout) {
                    vastProcessingTimeoutOutliers.getMeter(new NetworkAndApp(networkId, publisherAppId),
                            () -> meterApi.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR))
                            .incr();
                }
            } catch (Exception e) {
                LOGGER.error("For abmUserId=" + abmUserId + ", networkId=" + networkId + String.format(" -- Error building a valid Vast: %s", e), e);
                vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                        () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_RUNTIME_ERROR))
                        .incr();
                status = VastRequestStatus.FAIL.code;
                xml = constructEmptyVast();
            }
            sendVastRequestEvent(abmUserId, vastAdTagUrid, publisherAppId, status, bid.getCustomerEnv());

            debug("For abmUserId={},Response VAST xml returned : {} ", xml);
            return xml;

        }).exceptionally(ex -> {
            vastFailedResponseCount.getMeter(INTERNAL_RUNTIME_ERROR_OTHER_KEY,
                    () -> meterApi.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER))
                    .incr();
            return constructEmptyVast();
        });
    }

    private String constructEmptyVast() {
        return iAbEmptyVastResponse;
    }

    private VAST buildVast(String adTagUrid, Bid bid, Map<String, String> networkExt) {
        long startBuild = System.currentTimeMillis();
        VAST vast = new VAST();
        vast.setVersion("4.2");

        List<Ad> adsList = new ArrayList<>();
        Ad ad = new Ad();
        ad.setId(adTagUrid);

        Wrapper wrapper = new Wrapper();
        AdSystemType adSystemType = new AdSystemType();
        adSystemType.setValue("<![CDATA[AMS/ABM]]>");
        wrapper.setAdSystem(adSystemType);

        String adTagUri = mapToProviderUri(bid, networkExt);
        String cdataAdTagURI = "<![CDATA[" + adTagUri + "]]>";
        wrapper.setVastAdTagURI(cdataAdTagURI);
        wrapper.setImpression(Collections.singletonList(""));
        ad.setWrapper(wrapper);
        adsList.add(ad);
        vast.setAd(adsList);

        LOGGER.info("A call to VAST with id {} generated an AdTagUri {} ", adTagUrid, adTagUri);
        debug("VastResource.buildVast() consumed {} ", (System.currentTimeMillis() - startBuild));
        return vast;
    }

    public String marshal(VAST vast, Integer publisherAppId, Integer networkId) {
        long startMarshalling = System.currentTimeMillis();
        String output = "";
        StringWriter stringWriter = new StringWriter();
        try {
            Marshaller jaxbMarshaller = jaxbContext.createMarshaller();
            jaxbMarshaller.setProperty("com.sun.xml.internal.bind.characterEscapeHandler",
                    (CharacterEscapeHandler) (ch, start, length, isAttVal, writer) -> writer.write(ch, start, length));
            jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            jaxbMarshaller.setProperty(Marshaller.JAXB_SCHEMA_LOCATION, "vast.xsd");
            jaxbMarshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            jaxbMarshaller.marshal(vast, stringWriter);
            output = stringWriter.toString();
            vastSuccessResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                    () -> meterApi.vastSuccessResponseCount(networkId, publisherAppId))
                    .incr();
        } catch (Exception e) {
            vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                    () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_MARSHALLING_ERROR))
                    .incr();
            LOGGER.error("Error Occured while marshalling VAST {}", e.getMessage());
        }
        debug("VastResource.marshal() consumed " + (System.currentTimeMillis() - startMarshalling));
        return output;
    }

    private String mapToProviderUri(Bid bid, Map<String, String> networkExt) {
        long start = System.currentTimeMillis();
        debug("For abmUserId={}, networkId={}, bidRequestId={}, networkExt={} ", bid.getAbmUserId(), bid.getNetworkId(), bid.getBidRequestId(), networkExt);

        String adTagUri = Optional.ofNullable(networkExt)
                .map(extMap -> extMap.get(VAST_TAG_URI))
                .orElseThrow(() -> new ValidationException(LogMessages.ABMPUBSERV01));

        try {
            //debugging
            if (LOGGER.isDebugEnabled())
                expandBidExtDebugLogging(adTagUri, bid.getExt(), bid);

            Matcher matcher = PATTERN.matcher(adTagUri);

            if (StringUtils.isNotEmpty(adTagUri)) {
                while (matcher.find()) {
                    String matchedKey = matcher.group(2);
                    BidExtValue extValue = bid.getExt().get(matchedKey);
                    if (matchedKey.length() > 0 && extValue != null) {
                        adTagUri = adTagUri.replace("${" + matchedKey + "}", extValue.getValue());
                    } else {
                        LOGGER.warn("For abmUserId={}, adTagUri={}, networkId={}, No extValue found {} for key {} in bid {}. returning EMPTY AdTagUri ", bid.getAbmUserId(), adTagUri, bid.getNetworkId(), extValue, matchedKey, bid);
                        adTagUri = "";
                        break;
                    }
                }
                debug("Finalized mapped adTagUri {} ", adTagUri);
            } else {
                LOGGER.warn("Empty adTagUri to mapToProviderURi()", bid);
            }
        } catch (Exception e) {
            LOGGER.error("Internal processing error to mapToProviderURi(), {} ", e.getMessage());
        }
        debug("VastResource.mapToProviderUri() consumed " + (System.currentTimeMillis() - start));
        return adTagUri;
    }

    private void sendVastRequestEvent(Long userId, String adTagUriId, Integer publisherAppId, int status, String customerEnv) {
        EventTrackingRequest trackRequest = new EventTrackingRequest(customerEnv);
        trackRequest.publisherAppId = publisherAppId;
        trackRequest.eventType = EventType.KnnAdMediationVastRequest1;
        trackRequest.eventParams = EventType.KnnAdMediationVastRequest1(userId, adTagUriId, String.valueOf(status));

        trackingManager.submitTrackingRequest(trackRequest);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Logged VAST request Event for PublisherAppId [{}] and eventParams [{}]", trackRequest.publisherAppId, trackRequest.eventParams);
        }
    }

    private void debug(String baseMessage, Object... messages) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug(baseMessage, messages);
        }
    }

    private void expandBidExtDebugLogging(String adTagUri, Map<String, BidExtValue> bidExt, Bid bid) {
        LOGGER.debug("dsKey VAST_TAG_URI String extracted {} from bidExt {}, ", adTagUri, bidExt);
        if (bidExt != null) {
            StringBuilder bidExtKeysValuesBuilder = new StringBuilder();
            for (Map.Entry<String, BidExtValue> entry : bidExt.entrySet()) {
                bidExtKeysValuesBuilder.append("<").append(entry.getKey()).append("-").append(entry.getValue()).append(">");
            }
            LOGGER.debug("For abmUserId={}, networkId={}, extracting bid ext in <keys-values> form ={} from bid={}", bid.getAbmUserId(), bid.getNetworkId(), bidExtKeysValuesBuilder.toString(), bid);
        }
    }

    private boolean isNetworkVastApplicable(String networkName) {
        return "Amazon".equalsIgnoreCase(networkName) || "Verizon".equalsIgnoreCase(networkName);
    }
}