package com.abm.pubserver.util;

import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidExtValue;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.exception.ValidationException;
import com.abm.pubserver.model.vast.Ad;
import com.abm.pubserver.model.vast.VAST;
import com.abm.pubserver.model.vast.Wrapper;
import com.abm.pubserver.model.vast.enums.AdSystemType;
import com.abm.pubserver.net.AsyncHttpFetcher;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.net.KingHttpResponse;
import com.sun.xml.bind.marshaller.CharacterEscapeHandler;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import java.io.StringWriter;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.abm.pubserver.constants.Constants.IAB_EMPTY_VAST_RESPONSE;
import static com.abm.pubserver.constants.Constants.VAST_TAG_URI;
import static com.abm.pubserver.constants.Constants.MOCK_VAST_TAG_URI;

public class VastFetcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(VastFetcher.class);

    private static final Pattern PATTERN = Pattern.compile("(\\$\\{(.*?)\\})");

    private static JAXBContext jaxbContext;

    static {
        try {
            jaxbContext = JAXBContext.newInstance(VAST.class);
        } catch (JAXBException e) {
            LOGGER.error("Error creating JAXBContext");
        }
    }


     public static String getVast(AsyncHttpFetcherProvider provider, DefaultHttpConfig httpConfig, Bid bid, NetworkResult network,
                                  String vastAdTagUrid, AdsPubServerConfig adsPubServerConfig) {

         String xml = null;
         if (adsPubServerConfig.isVastUsingUrlOn()) {
             xml = getVastUsingUrl(adsPubServerConfig, provider, httpConfig, mapToProviderUri(bid, network.getExt(), adsPubServerConfig.isVastFromMockServerOn()));
         } else {
             VAST vast = buildVast(vastAdTagUrid, bid, network.getExt());
             xml = marshal(vast, bid.getPublisherAppId(), bid.getNetworkId());
         }

         if (xml == null || xml.length() == 0) {
             xml = constructEmptyVast();
         }
         return xml;
     }


    private static String constructEmptyVast() {
        return IAB_EMPTY_VAST_RESPONSE;
    }

    private static VAST buildVast(String adTagUrid, Bid bid, Map<String, String> networkExt) {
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

        String adTagUri = mapToProviderUri(bid, networkExt, false);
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

    public static String marshal(VAST vast, Integer publisherAppId, Integer networkId) {
        long startMarshalling = System.currentTimeMillis();
        String output = "";
        StringWriter stringWriter = new StringWriter();
        try {
            Marshaller jaxbMarshaller = jaxbContext.createMarshaller();
            jaxbMarshaller.setProperty("com.sun.xml.bind.characterEscapeHandler",
                    (CharacterEscapeHandler) (ch, start, length, isAttVal, writer) -> writer.write(ch, start, length));
            jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            jaxbMarshaller.setProperty(Marshaller.JAXB_SCHEMA_LOCATION, "vast.xsd");
            jaxbMarshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            jaxbMarshaller.marshal(vast, stringWriter);
            output = stringWriter.toString();
//            vastSuccessResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
//                    () -> meterApi.vastSuccessResponseCount(networkId, publisherAppId))
//                    .incr();
        } catch (Exception e) {
//            vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
//                    () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_MARSHALLING_ERROR))
//                    .incr();
            LOGGER.error("Error Occured while marshalling VAST {}", e.getMessage());
        }
        debug("VastResource.marshal() consumed " + (System.currentTimeMillis() - startMarshalling));
        return output;
    }


    private static String mapToProviderUri(Bid bid, Map<String, String> networkExt, boolean vastFromMock) {
        String mockVastUrl = null;
        long start = System.currentTimeMillis();
        debug("For abmUserId={}, networkId={}, bidRequestId={}, networkExt={} ", bid.getAbmUserId(), bid.getNetworkId(), bid.getBidRequestId(), networkExt);

        mockVastUrl = Optional.ofNullable(networkExt)
                .map(extMap -> extMap.get(MOCK_VAST_TAG_URI))
                .orElse(null);
        if (mockVastUrl == null || "".equals(mockVastUrl) || !(vastFromMock)) { //if mock vast url is present and if we should not  fetch vast from mock server
            String adTagUri = Optional.ofNullable(networkExt)
                    .map(extMap -> extMap.get(VAST_TAG_URI))
                    .orElseThrow(() -> new ValidationException(LogMessages.ABMPUBSERV01));

            try {
                expandBidExtDebugLogging(adTagUri, bid.getExtKeyValues(), bid);

                Matcher matcher = PATTERN.matcher(adTagUri);

                if (StringUtils.isNotEmpty(adTagUri)) {
                    while (matcher.find()) {
                        String matchedKey = matcher.group(2);
                        BidExtValue extValue = bid.getExtKeyValues().get(matchedKey);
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
       return mockVastUrl;
    }


    /**
     * Returns the Vast using the specified vast URL
     * @param url vast url
     * @return Vast xml
     */
    private static String getVastUsingUrl(AdsPubServerConfig adsPubServerConfig, AsyncHttpFetcherProvider provider, DefaultHttpConfig httpConfig, String url)
    {
        final StringBuilder vast = new StringBuilder();
        AsyncHttpFetcher asyncFetcher = provider.get(httpConfig);
        URI vastUrl;
        try {
            vastUrl = new URI(url);
        } catch (URISyntaxException e) {
            LOGGER.error("Invalid url specified for Vast {}", url);
            return null;
        }
        CompletableFuture<KingHttpResponse> futureResponse = null;
        futureResponse = asyncFetcher.get(vastUrl).exceptionally(ex -> {
            LOGGER.error("Failed in getting Vast url {}", ex);
            throw new RuntimeException(ex);
        });
        try {
            KingHttpResponse httpResponse =  futureResponse.get(adsPubServerConfig.getVastProcessingOutlierTimeout(), TimeUnit.MILLISECONDS);
            if (httpResponse.getStatus() != 200) {
                LOGGER.error("Failed in getting Vast url - http response status code{}", httpResponse.getStatus());
                return null;
            }
            String httpBody = httpResponse.getBody();
            vast.append(httpBody);
            return vast.toString();
        } catch (Exception e) {
            LOGGER.error("Failed to get vast using url {}",  e);
        }
        return null;
    }

    private static void debug(String baseMessage, Object... messages) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug(baseMessage, messages);
        }
    }

    private static void expandBidExtDebugLogging(String adTagUri, Map<String, BidExtValue> bidExt, Bid bid) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("dsKey VAST_TAG_URI String extracted {} from bidExt {}, ", adTagUri, bidExt);
            if (bidExt != null) {
                StringBuilder bidExtKeysValuesBuilder = new StringBuilder();
                for (Map.Entry<String, BidExtValue> entry : bidExt.entrySet()) {
                    bidExtKeysValuesBuilder.append("<").append(entry.getKey()).append("-").append(entry.getValue()).append(">");
                }
                LOGGER.debug("For abmUserId={}, networkId={}, extracting bid ext in <keys-values> form ={} from bid={}", bid.getAbmUserId(), bid.getNetworkId(), bidExtKeysValuesBuilder.toString(), bid);
            }
        }
    }

}
