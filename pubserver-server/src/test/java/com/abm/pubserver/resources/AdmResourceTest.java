package com.abm.pubserver.resources;

import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.util.TestHelper.mockMetrics;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AdmResourceTest {

    CacheableMetrics mockCacheableMetrics;
    BidRepository mockBidRepository;
    AdmResource admResource;

    @BeforeEach
    public void setUp() {
        /* Setup Mock Objects */
        this.mockCacheableMetrics = mockMetrics();
        this.mockBidRepository = mock(BidRepository.class);

        this.admResource = new AdmResource(mockCacheableMetrics, mockBidRepository);
    }

    @Test
    public void testGetAdmValid() throws Exception {
        when(mockBidRepository.getAdm(eq("test-key"))).thenReturn(CompletableFuture.completedFuture("test-value"));

        String result = admResource.getAdm("test-key").get();
        Assertions.assertEquals("test-value", result);
    }

    @Test
    public void testGetAdmError() throws Exception {
        when(mockBidRepository.getAdm(eq("test-key"))).thenReturn(CompletableFuture.failedFuture(new RuntimeException("error")));

        String result = admResource.getAdm("test-key").get();
        Assertions.assertEquals("", result);
    }
}
