package com.abm.pubserver.util;

import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidKeyValue;
import com.abm.auction.bid.model.BidSource;
import com.abm.auction.bid.model.BidStatus;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.meters.CacheableMetrics;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.abm.pubserver.constants.Constants.*;
import static org.mockito.Mockito.mock;

public class TestHelper {

    private static final String PANGLE_MINIMUM_PRICE = "pamp";
    private static final String TEST_VAST = "<vast>test</vast>";
    private static final String BID_PART = "BidPart";


    public static Bid buildPangleBid() {

        Bid bid = new Bid(BidStatus.VALID, BidSource.CACHE, PANGLE_NETWORK_ID, System.currentTimeMillis() + 1800L * 1000);
        bid.setBidRequestId("test-pangle-bid-request-id");
        bid.setCurrency("USD");
        bid.setImpId("c74d648d-afb2-44f8-95e4-57707b2f0c1f");
        bid.setPrice(new BigDecimal("1.25"));
        bid.setAbmUserId(99999L);
        bid.setPublisherAppId(8033841);
        bid.setWinUrl("test-win-url");
        bid.setCustomerEnv("dev");

        Map<String, BidKeyValue> ext = new ConcurrentHashMap<>();
        ext.put(AD_TAG_URI_ID, new BidKeyValue(AD_TAG_URI_ID, "test-ad-tag-uri-id"));
        ext.put(MINIMUM_PRICE, new BidKeyValue(MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(ABM_PRICE, new BidKeyValue(ABM_PRICE, bid.getPrice().toString()));
        ext.put(PANGLE_MINIMUM_PRICE, new BidKeyValue(PANGLE_MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(TAG_ADM_HAS_VAST, new BidKeyValue(null, "true"));
        bid.setExtKeyValues(ext);
        return bid;
    }

    public static Bid buildMicrosoftBid() {

        Bid bid = new Bid(BidStatus.VALID, BidSource.CACHE, MICROSOFT_NETWORK_ID, System.currentTimeMillis() + 1800L * 1000);
        bid.setBidRequestId("test-microsoft-bid-request-id");
        bid.setCurrency("USD");
        bid.setImpId("c74d648d-afb2-44f8-95e4-57707b2f0c1f");
        bid.setPrice(new BigDecimal("1.25"));
        bid.setAbmUserId(99999L);
        bid.setPublisherAppId(8033841);
        bid.setWinUrl("test-win-url");
        bid.setCustomerEnv("dev");

        Map<String, BidKeyValue> ext = new ConcurrentHashMap<>();
        ext.put(AD_TAG_URI_ID, new BidKeyValue(AD_TAG_URI_ID, "test-ad-tag-uri-id"));
        ext.put(MINIMUM_PRICE, new BidKeyValue(MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(ABM_PRICE, new BidKeyValue(ABM_PRICE, bid.getPrice().toString()));
        ext.put(BID_PART, new BidKeyValue(BID_PART, "ms"));
        ext.put(TAG_ADM_HAS_VAST, new BidKeyValue(null, "true"));
        bid.setExtKeyValues(ext);
        return bid;
    }

    public static Bid buildSmartclipBid() {

        Bid bid = new Bid(BidStatus.VALID, BidSource.CACHE, SMARTCLIP_NETWORK_ID, System.currentTimeMillis() + 1800L * 1000);
        bid.setBidRequestId("test-smartclip-bid-request-id");
        bid.setCurrency("USD");
        bid.setImpId("c74d648d-afb2-44f8-95e4-57707b2f0c1f");
        bid.setPrice(new BigDecimal("1.25"));
        bid.setAbmUserId(99999L);
        bid.setPublisherAppId(8033841);
        bid.setWinUrl("test-win-url");
        bid.setCustomerEnv("dev");

        Map<String, BidKeyValue> ext = new ConcurrentHashMap<>();
        ext.put(AD_TAG_URI_ID, new BidKeyValue(AD_TAG_URI_ID, "test-ad-tag-uri-id"));
        ext.put(MINIMUM_PRICE, new BidKeyValue(MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(ABM_PRICE, new BidKeyValue(ABM_PRICE, bid.getPrice().toString()));
        ext.put(BID_PART, new BidKeyValue(BID_PART, "sc"));
        ext.put(TAG_ADM_HAS_VAST, new BidKeyValue(null, "true"));
        bid.setExtKeyValues(ext);
        return bid;
    }

    public static NetworkResult buildPangleNetworkResult() {
        NetworkResult networkResult = new NetworkResult();
        networkResult.setName("Pangle");
        networkResult.setDisplayName("Pangle");
        networkResult.setIsEnabled(1);
        networkResult.setExtNetworkId("6");
        return networkResult;
    }

    public static NetworkResult buildMicrosoftNetworkResult() {
        NetworkResult networkResult = new NetworkResult();
        networkResult.setName("Microsoft");
        networkResult.setDisplayName("Microsoft");
        networkResult.setIsEnabled(1);
        networkResult.setExtNetworkId("9");
        return networkResult;
    }

    public static NetworkResult buildSmartclipNetworkResult() {
        NetworkResult networkResult = new NetworkResult();
        networkResult.setName("Smartclip");
        networkResult.setDisplayName("Smartclip");
        networkResult.setIsEnabled(1);
        networkResult.setExtNetworkId("14");
        return networkResult;
    }

    public static CacheableMetrics mockMetrics() {
        return mock(CacheableMetrics.class, invocation -> {
            if (Counter.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Counter.class);
            } else if (Sampler.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Sampler.class);
            } else if (Value.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Value.class);
            } else {
                throw new IllegalArgumentException("Return type " + invocation.getMethod().getReturnType() + " is not supported for mocked metrics");
            }
        });
    }

    public static String getTestVast() {
        return TEST_VAST;
    }

    public static String getEmptyVast() {
        return "";
    }
}
