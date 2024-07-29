package com.abm.pubserver.util;

import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidKeyValue;
import com.abm.auction.bid.model.BidSource;
import com.abm.auction.bid.model.BidStatus;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.bigtable.BidMeta;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static com.abm.pubserver.constants.Constants.*;
import static org.mockito.Mockito.mock;

public class TestHelper {


    private static final String TEST_VAST = "<vast>test</vast>";
    private static final String AMAZON_VAST_URL = "https://c.amazon-adsystem.com/eu/e/msdk/vast?b=JCswinVBmMVJOKIjXtVFNc8AAAGQ3FhJDgMAAA-qBgBhcHNfbHR0bF9iaWQxICBhcHNfdHhuX2ltcDEgICB6YBbr&ps=mVp4";

    public static Bid buildBid(int networkId, String networkName, HashMap<String, BidKeyValue> extKv, boolean savedInSpanner) {

        Bid bid = new Bid(BidStatus.VALID, BidSource.CACHE, networkId, System.currentTimeMillis() + 1800L * 1000);
        bid.setAuctionId(123456L);
        bid.setBidRequestId("test-" + networkName.toLowerCase() + "-bid-request-id");
        bid.setCurrency("USD");
        bid.setImpId("c74d648d-afb2-44f8-95e4-57707b2f0c1f");
        bid.setPrice(new BigDecimal("1.25"));
        bid.setAbmUserId(99999L);
        bid.setPublisherAppId(8033841);
        bid.setWinUrl("test-win-url");
        bid.setCustomerEnv("dev");
        bid.setExtKeyValues(extKv);
        bid.setSavedInSpanner(savedInSpanner);
        return bid;
    }

    public static NetworkResult buildNetworkResult(int networkId, String networkName) {
        NetworkResult networkResult = new NetworkResult();
        networkResult.setName(networkName);
        networkResult.setDisplayName(networkName);
        networkResult.setIsEnabled(1);
        networkResult.setExtNetworkId(String.valueOf(networkId));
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

    public static String getAmazonVast() {
        return AMAZON_VAST_URL;
    }

    public static String getEmptyVast() {
        return "";
    }

    public static HashMap<String, BidKeyValue> getCommonBidExtKv(){
        HashMap<String, BidKeyValue> extKv = new HashMap<>();
        extKv.put(AD_TAG_URI_ID, new BidKeyValue(AD_TAG_URI_ID, "test-ad-tag-uri-id"));
        extKv.put(MINIMUM_PRICE, new BidKeyValue(MINIMUM_PRICE, "1.25"));
        extKv.put(ABM_PRICE, new BidKeyValue(ABM_PRICE, "1.25"));
        extKv.put(TAG_ADM_HAS_VAST, new BidKeyValue(null, "true"));
        return extKv;
    }
}
