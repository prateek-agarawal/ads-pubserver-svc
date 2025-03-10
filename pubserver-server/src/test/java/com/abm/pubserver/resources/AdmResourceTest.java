package com.abm.pubserver.resources;

import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.mock.SpannerRepositoryMock;
import com.abm.ssp.common.data.bigtable.BidMeta;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.king.pflight.config.StaticConfig;
import org.checkerframework.checker.units.qual.A;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.config.BidMetaStorage.BIGTABLE;
import static com.abm.pubserver.config.BidMetaStorage.SPANNER;
import static com.abm.pubserver.util.TestHelper.mockMetrics;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AdmResourceTest {

    CacheableMetrics mockCacheableMetrics;
    BidRepository mockBidRepository;
    SpannerRepositoryMock mockSpannerRepository;
    AdmResource admResource;

    @BeforeEach
    public void setUp() {
        /* Setup Mock Objects */
        this.mockCacheableMetrics = mockMetrics();
        this.mockBidRepository = mock(BidRepository.class);
        this.mockSpannerRepository = new SpannerRepositoryMock();

        AdsPubServerConfig adsPubServerConfig = mock(AdsPubServerConfig.class);
        when(adsPubServerConfig.getReadBidMetaFrom()).thenReturn(new BidMetaStorage[]{SPANNER, BIGTABLE});

        StaticConfig staticConfig = mock(StaticConfig.class);
        when(staticConfig.get(eq("adspubserver"), eq(AdsPubServerConfig.class))).thenReturn(adsPubServerConfig);

        this.admResource = new AdmResource(mockCacheableMetrics, mockBidRepository, mockSpannerRepository, staticConfig);
    }

    @Test
    public void testGetAdmValid() throws Exception {
        BidMeta bidMeta = new BidMeta();
        bidMeta.setAdm(ByteBuffer.wrap("test-value".getBytes()));
        when(mockBidRepository.getBidMeta(eq("test-key"))).thenReturn(CompletableFuture.completedFuture(bidMeta));
        when(mockBidRepository.getAdm(eq("test-key"))).thenReturn(CompletableFuture.completedFuture("test-value"));

        String result = admResource.getAdm("test-key", null, null, null).get();
        Assertions.assertEquals("test-value", result);
    }

    @Test
    public void testGetAdmValid_1() throws Exception {
        BidMeta bidMeta = new BidMeta();
        bidMeta.setAuctionId(123L);
        bidMeta.setNetworkId(10);
        bidMeta.setAdm(ByteBuffer.wrap("test-value".getBytes()));
        when(mockBidRepository.getBidMeta(eq("test-key"))).thenReturn(CompletableFuture.completedFuture(null));
        mockSpannerRepository.saveBidMeta(bidMeta);

        String result = admResource.getAdm("test-key", 123L, 10, null).get();
        mockSpannerRepository.bidMetaMap.remove("123,10");
        Assertions.assertEquals("test-value", result);
    }

    @Test
    public void testGetAdmValidSpanner() throws Exception {
        BidMeta bidMeta = new BidMeta();
        bidMeta.setAuctionId(123L);
        bidMeta.setNetworkId(10);
        bidMeta.setAdm(ByteBuffer.wrap("test-value".getBytes()));
        mockSpannerRepository.saveBidMeta(bidMeta);
        when(mockBidRepository.getBidMeta(eq("test-key"))).thenReturn(CompletableFuture.completedFuture(null));

        String result = admResource.getAdm(null, 123L, 10, null).get();
        mockSpannerRepository.bidMetaMap.remove("123,10");
        Assertions.assertEquals("test-value", result);
    }

    @Test
    public void testGetAdmError() throws Exception {
        when(mockBidRepository.getBidMeta(eq("test-key"))).thenReturn(CompletableFuture.failedFuture(new RuntimeException("error")));

        String result = admResource.getAdm("test-key", null, null, null).get();
        Assertions.assertEquals("", result);
    }
}
