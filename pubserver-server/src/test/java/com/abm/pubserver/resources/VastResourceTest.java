package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCacheV2;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.auction.bid.model.BidKeyValue;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.TestHelper;
import com.abm.ssp.common.data.bigtable.BidMeta;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.config.BidMetaStorage.SPANNER;
import static com.abm.pubserver.constants.Constants.AMAZON_NETWORK_ID;
import static com.abm.pubserver.constants.Constants.IAB_EMPTY_VAST_RESPONSE;
import static com.abm.pubserver.constants.Constants.MICROSOFT_NETWORK_ID;
import static com.abm.pubserver.constants.Constants.PANGLE_NETWORK_ID;
import static com.abm.pubserver.constants.Constants.SMARTCLIP_NETWORK_ID;
import static com.abm.pubserver.constants.Constants.VAST_API_METER_NAME;
import static com.abm.pubserver.util.TestHelper.getCommonBidExtKv;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.internal.verification.VerificationModeFactory.times;

public class VastResourceTest {

    private static final String PANGLE_MINIMUM_PRICE = "pamp";
    private static final String BID_PART = "BidPart";

    BidCacheV2 mockBidCache;
    CacheFacade mockCacheFacade;
    TimeProvider mockTimeProvider;
    AsyncHttpFetcherProvider mockAsyncHttpFetcherProvider;
    CacheableMetrics mockCacheableMetrics;
    BidRepository mockBidRepository;
    SpannerRepository mockSpannerRepository;
    StaticConfig mockStaticConfig;
    AdsPubServerConfig mockAdsPubServerConfig;
    DefaultHttpConfig mockDefaultHttpConfig;
    Counter mockCounter;
    Sampler mockSampler;
    VastResource vastResource;

    @BeforeEach
    public void setUp() {

        /* Setup Mock Objects */
        this.mockBidCache = mock(BidCacheV2.class);
        this.mockCacheFacade = mock(CacheFacade.class);
        this.mockTimeProvider = mock(TimeProvider.class);
        this.mockAsyncHttpFetcherProvider = mock(AsyncHttpFetcherProvider.class);
        this.mockCacheableMetrics = mock(CacheableMetrics.class);
        this.mockBidRepository = mock(BidRepository.class);
        this.mockSpannerRepository = mock(SpannerRepository.class);
        this.mockStaticConfig = mock(StaticConfig.class);
        this.mockAdsPubServerConfig = mock(AdsPubServerConfig.class);
        this.mockDefaultHttpConfig = mock(DefaultHttpConfig.class);
        this.mockCounter = mock(Counter.class);
        this.mockSampler = mock(Sampler.class);

        when(mockAdsPubServerConfig.getReadBidMetaFrom()).thenReturn(new BidMetaStorage[]{SPANNER});
        when(mockStaticConfig.get("adspubserver", AdsPubServerConfig.class)).thenReturn(mockAdsPubServerConfig);
        when(mockStaticConfig.get("httpconfig.amazon", DefaultHttpConfig.class)).thenReturn(mockDefaultHttpConfig);

        when(mockCacheableMetrics.apiRequestCount(eq(VAST_API_METER_NAME), any(), any())).thenReturn(mockCounter);
        when(mockCacheableMetrics.vastFailedResponseCount(anyInt(), anyInt(), anyString())).thenReturn(mockCounter);
        when(mockCacheableMetrics.vastSuccessResponseCount(anyInt(), anyInt())).thenReturn(mockCounter);
        when(mockCacheableMetrics.vastRequestCount(anyInt(), anyInt())).thenReturn(mockCounter);
        when(mockCacheableMetrics.spannerOperationCount(anyString(), anyString(), anyString(), anyString())).thenReturn(mockCounter);
        when(mockCacheableMetrics.spannerOperationProcessingTime(anyString(), anyString())).thenReturn(mockSampler);
        when(mockCacheableMetrics.vastCallProcessingTime()).thenReturn(mockSampler);

        when(mockTimeProvider.getCurrentTimeNanos()).thenReturn(System.nanoTime());


        this.vastResource = new VastResource(mockBidCache, mockCacheFacade,
                mockCacheableMetrics, mockTimeProvider,
                mockBidRepository,
                mockSpannerRepository,
                mockStaticConfig);

    }

    @Test
    public void testGetVastPangleValidBidCacheExists() throws Exception {

        /* Setup Test Data */
        HashMap<String, BidKeyValue> bidExtKv = getCommonBidExtKv();
        bidExtKv.put(PANGLE_MINIMUM_PRICE, new BidKeyValue(PANGLE_MINIMUM_PRICE, "1.25"));
        CompletableFuture<Collection<Bid>> bidFuture = CompletableFuture.completedFuture(List.of(TestHelper.buildBid(PANGLE_NETWORK_ID, "Pangle", bidExtKv, false)));

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(PANGLE_NETWORK_ID, "Pangle"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getTestVast());

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(TestHelper.getTestVast(), vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastPangleValidBidCacheMissing() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(PANGLE_NETWORK_ID, "Pangle"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getEmptyVast());


        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastPangleValidBidCachePresentVastMissingInBigTable() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(PANGLE_NETWORK_ID, "Pangle"));

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastMicrosoftValidBidCacheExists() throws Exception {

        /* Setup Test Data */
        HashMap<String, BidKeyValue> bidExtKv = getCommonBidExtKv();
        bidExtKv.put(BID_PART, new BidKeyValue(BID_PART, "ms"));
        CompletableFuture<Collection<Bid>> bidFuture = CompletableFuture.completedFuture(List.of(TestHelper.buildBid(MICROSOFT_NETWORK_ID, "Microsoft", bidExtKv, false)));

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(MICROSOFT_NETWORK_ID, "Microsoft"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getTestVast());

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(TestHelper.getTestVast(), vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastMicrosoftValidBidCacheMissing() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(MICROSOFT_NETWORK_ID, "Microsoft"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getEmptyVast());


        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastMicrosoftValidBidCachePresentVastMissingInBigTable() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(MICROSOFT_NETWORK_ID, "Microsoft"));

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastSmartclipValidBidCacheExists() throws Exception {

        /* Setup Test Data */
        HashMap<String, BidKeyValue> bidExtKv = getCommonBidExtKv();
        bidExtKv.put(BID_PART, new BidKeyValue(BID_PART, "sc"));
        CompletableFuture<Collection<Bid>> bidFuture = CompletableFuture.completedFuture(List.of(TestHelper.buildBid(SMARTCLIP_NETWORK_ID, "Smartclip", bidExtKv, false)));

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(SMARTCLIP_NETWORK_ID, "Smartclip"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getTestVast());

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(TestHelper.getTestVast(), vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastSmartclipValidBidCacheMissing() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(SMARTCLIP_NETWORK_ID, "Smartclip"));
        when(mockBidRepository.getVast(anyString())).thenReturn(TestHelper.getEmptyVast());


        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }

    @Test
    public void testGetVastSmartclipValidBidCachePresentVastMissingInBigTable() throws Exception {

        /* Setup Test Data */

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(SMARTCLIP_NETWORK_ID, "Smartclip"));

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });
    }

    @Test
    public void testAmazonVast() throws Exception {

        /* Setup Test Data */
        HashMap<String, BidKeyValue> bidExtKv = getCommonBidExtKv();
        bidExtKv.put("amznregion", new BidKeyValue("amznregion", "us-west-1"));
        bidExtKv.put("amzn_vid", new BidKeyValue("amzn_vid", "IvcFsK8h9vc0zuAmQJBuuBYAAAFwEk2wVQMAAA-qBlH9qnE"));
        bidExtKv.put("amznslots", new BidKeyValue("amznslots", "mVp129"));
        CompletableFuture<Collection<Bid>> bidFuture = CompletableFuture.completedFuture(List.of(TestHelper.buildBid(AMAZON_NETWORK_ID, "Amazon", bidExtKv, true)));
        BidMeta bidMeta = new BidMeta();
        bidMeta.setNetworkId(AMAZON_NETWORK_ID);
        ByteBuffer byteBuffer = ByteBuffer.wrap(TestHelper.getAmazonVast().getBytes());
        bidMeta.setAdm(byteBuffer);
        CompletableFuture<BidMeta> bidMetaFuture = CompletableFuture.completedFuture(bidMeta);

        /* Setup Mock Objects */
        when(mockBidCache.getBids(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(AMAZON_NETWORK_ID)).thenReturn(TestHelper.buildNetworkResult(AMAZON_NETWORK_ID, "Amazon"));
        when(mockSpannerRepository.getBidMetaByIndex(123456, 4, 1)).thenReturn(bidMetaFuture);

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-amazon-bid-key");
        String result = vastFuture.get();

        /* Assert Test Results */
        verify(this.mockSpannerRepository, times(1)).getBidMetaByIndex(anyLong(), anyInt(), anyInt());
        assertTrue(result.contains("https://c.amazon-adsystem.com/eu/e/msdk/vast?b=JCswinVBmMVJOKIjXtVFNc8AAAGQ3FhJDgMAAA-qBgBhcHNfbHR0bF9iaWQxICBhcHNfdHhuX2ltcDEgICB6YBbr&ps=mVp4"));
        assertTrue(result.contains("&rnd=")); //inserted cacheBuster
    }
}
