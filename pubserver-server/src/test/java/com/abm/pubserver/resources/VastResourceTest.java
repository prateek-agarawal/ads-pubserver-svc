package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.pubserver.bridgesvc.BridgeServiceRequest;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.mock.SpannerRepositoryMock;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.TestHelper;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.king.metrics.metering.Counter;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.config.BidMetaStorage.BIGTABLE;
import static com.abm.pubserver.config.BidMetaStorage.SPANNER;
import static com.abm.pubserver.constants.Constants.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.internal.verification.VerificationModeFactory.times;

public class VastResourceTest {

    BidCache mockBidCache;
    CacheFacade mockCacheFacade;
    PubServerEventTracker mockPubServerEventTracker;
    TimeProvider mockTimeProvider;
    AsyncHttpFetcherProvider mockAsyncHttpFetcherProvider;
    private DefaultHttpConfig httpConfig;
    private AdsPubServerConfig adsPubServerConfig;
    CacheableMetrics mockCacheableMetrics;
    BidRepository mockBidRepository;
    SpannerRepository mockSpannerRepository;
    StaticConfig mockStaticConfig;
    AdsPubServerConfig mockAdsPubServerConfig;
    DefaultHttpConfig mockDefaultHttpConfig;
    Counter mockCounter;
    VastResource vastResource;

    @BeforeEach
    public void setUp() {

        /* Setup Mock Objects */
        this.mockBidCache = mock(BidCache.class);
        this.mockCacheFacade = mock(CacheFacade.class);
        this.mockPubServerEventTracker = mock(PubServerEventTracker.class);
        this.mockTimeProvider = mock(TimeProvider.class);
        this.mockAsyncHttpFetcherProvider = mock(AsyncHttpFetcherProvider.class);
        this.mockCacheableMetrics = mock(CacheableMetrics.class);
        this.mockBidRepository = mock(BidRepository.class);
        this.mockSpannerRepository = new SpannerRepositoryMock();
        this.mockStaticConfig = mock(StaticConfig.class);
        this.mockAdsPubServerConfig = mock(AdsPubServerConfig.class);
        this.mockDefaultHttpConfig = mock(DefaultHttpConfig.class);
        this.mockCounter = mock(Counter.class);


        when(mockAdsPubServerConfig.getReadBidMetaFrom()).thenReturn(new BidMetaStorage[]{SPANNER, BIGTABLE});
        when(mockStaticConfig.get("adspubserver", AdsPubServerConfig.class)).thenReturn(mockAdsPubServerConfig);
        when(mockStaticConfig.get("httpconfig.amazon", DefaultHttpConfig.class)).thenReturn(mockDefaultHttpConfig);
        when(mockCacheableMetrics.apiRequestCount(eq(VAST_API_METER_NAME), any(), any())).thenReturn(mockCounter);
        when(mockCacheableMetrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND)).thenReturn(mockCounter);
        when(mockCacheableMetrics.vastSuccessResponseCount(anyInt(), anyInt())).thenReturn(mockCounter);
        when(mockTimeProvider.getCurrentTimeNanos()).thenReturn(System.nanoTime());
        doNothing().when(mockPubServerEventTracker).submitTrackingRequest(any(BridgeServiceRequest.class));



        this.vastResource = new VastResource(mockBidCache, mockCacheFacade,
                mockCacheableMetrics, mockTimeProvider,
                mockAsyncHttpFetcherProvider,
                mockBidRepository,
                mockSpannerRepository,
                mockStaticConfig);

    }

    @Test
    public void testGetVastPangleValidBidCacheExists() throws Exception {

        /* Setup Test Data */
        CompletableFuture<Bid> bidFuture = CompletableFuture.completedFuture(TestHelper.buildPangleBid());

        /* Setup Mock Objects */
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildPangleNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildPangleNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(PANGLE_NETWORK_ID)).thenReturn(TestHelper.buildPangleNetworkResult());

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
        CompletableFuture<Bid> bidFuture = CompletableFuture.completedFuture(TestHelper.buildMicrosoftBid());

        /* Setup Mock Objects */
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildMicrosoftNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildMicrosoftNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(MICROSOFT_NETWORK_ID)).thenReturn(TestHelper.buildMicrosoftNetworkResult());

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
        CompletableFuture<Bid> bidFuture = CompletableFuture.completedFuture(TestHelper.buildSmartclipBid());

        /* Setup Mock Objects */
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(bidFuture);
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildSmartclipNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildSmartclipNetworkResult());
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
        when(mockBidCache.getBid(any(BidCacheKey.class))).thenReturn(CompletableFuture.completedFuture(null));
        when(mockCacheFacade.getNetworkById(SMARTCLIP_NETWORK_ID)).thenReturn(TestHelper.buildSmartclipNetworkResult());

        /* Execute Test */
        CompletableFuture<String> vastFuture = this.vastResource.getVast("test-bid-key");

        /* Assert Test Results */
        vastFuture.thenApply(vastStr -> {
            Assertions.assertEquals(IAB_EMPTY_VAST_RESPONSE, vastStr);
            verify(this.mockBidRepository, times(1)).getVast(anyString());
            return vastStr;
        });

    }
}
