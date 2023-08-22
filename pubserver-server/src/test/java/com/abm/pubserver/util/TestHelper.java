package com.abm.pubserver.util;

import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidExtValue;
import com.abm.auction.bid.model.BidStatus;
import com.abm.mediation.view.NetworkResult;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.abm.pubserver.constants.Constants.*;

public class TestHelper {

    private static final String PANGLE_MINIMUM_PRICE = "pamp";
    private static final String TEST_VAST = "<vast>test</vast>";

    public static Bid buildPangleBid() {

        Bid bid = new Bid(1800L);
        bid.setStatus(BidStatus.VALID.id);
        bid.setBidRequestId("test-pangle-bid-request-id");
        bid.setCurrency("USD");
        bid.setId("c74d648d-afb2-44f8-95e4-57707b2f0c1f");
        bid.setPrice(new BigDecimal("1.25"));
        bid.setAbmUserId(99999L);
        bid.setPublisherAppId(8033841);
        bid.setWinUrl("test-win-url");
        bid.setNetworkId(PANGLE_NETWORK_ID);
        bid.setCustomerEnv("dev");

        Map<String, BidExtValue> ext = new ConcurrentHashMap<>();
        ext.put(AD_TAG_URI_ID, new BidExtValue(AD_TAG_URI_ID, "test-ad-tag-uri-id"));
        ext.put(MINIMUM_PRICE, new BidExtValue(MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(ABM_PRICE, new BidExtValue(ABM_PRICE, bid.getPrice().toString()));
        ext.put(PANGLE_MINIMUM_PRICE, new BidExtValue(PANGLE_MINIMUM_PRICE, bid.getPrice().toString()));
        ext.put(TAG_ADM_HAS_VAST, new BidExtValue(null, "true"));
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

    public static String getTestVast() {
        return TEST_VAST;
    }

    public static String getEmptyVast() {
        return "";
    }
}
