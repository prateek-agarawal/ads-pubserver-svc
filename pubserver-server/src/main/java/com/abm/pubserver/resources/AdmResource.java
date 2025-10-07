package com.abm.pubserver.resources;

import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;

import com.google.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static com.abm.pubserver.constants.Constants.ADM_API_METER_NAME;
import static com.abm.pubserver.resources.VastResource.decodeBuffer;

/**
 * This class provides an API endpoint to fetch adm for a AdMob and ABM Flight.
 */
//  URL format: https://ams.king.com/pserver/v1/adm?key=${BID_CACHE_KEY}&aid=${AUCTION_ID}&nid=${NETWORK_ID}&idx=${INDEX};
@Slf4j
@Path("/v1/adm")
@Produces(MediaType.TEXT_PLAIN)
public class AdmResource {

    private final CacheableMetrics metrics;
    private final SpannerRepository spannerRepository;

    @Inject
    public AdmResource(CacheableMetrics metrics,
                       SpannerRepository spannerRepository) {
        this.metrics = metrics;
        this.spannerRepository = spannerRepository;
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public CompletableFuture<String> getAdm(@QueryParam("key") String bidCacheKey, @QueryParam("aid") Long auctionId, @QueryParam("nid") Integer networkId, @QueryParam("idx") @DefaultValue("-1") Integer index) {
        metrics.apiRequestCount(ADM_API_METER_NAME, networkId, null).incr();
        return loadFromSpannerByIndex(auctionId, networkId, index).handleAsync((byteBuffer, ex) -> {
            try {
                if (byteBuffer != null) {
                    String decodedAdm = decodeBuffer(byteBuffer);
                    log.debug("Retrieved decoded adm from repository: {}", decodedAdm);
                    return decodedAdm;
                } else {
                    metrics.failResponseCount("null_bid_meta", networkId, null).incr();
                    log.debug("Null bidMeta for {}", bidCacheKey);
                }
                if (ex != null) {
                    metrics.failResponseCount(ADM_API_METER_NAME, networkId, null).incr();
                    log.error("Error getting adm, bidCacheKey:{}, auctionId:{}, networkId:{}, index:{}", bidCacheKey, auctionId, networkId, index, ex);
                }
            } catch (Exception e) {
                metrics.failResponseCount("adm_error", networkId, null).incr();
                log.error("Adm resource error", e);
            }
            return "";
        });
    }

    private CompletableFuture<ByteBuffer> loadFromSpannerByIndex(Long auctionId, Integer networkId, Integer index) {
        long startTime = System.nanoTime();
        metrics.spannerOperationCount(networkId.toString(), "read", "read", ADM_API_METER_NAME).incr();
        return spannerRepository.getBidMetaByIndex(auctionId, networkId, index).handle((bidMeta, ex) -> {
            metrics.spannerOperationProcessingTime(networkId.toString(), "read").sample(System.nanoTime() - startTime);
            if (bidMeta != null) {
                metrics.spannerOperationCount(networkId.toString(), "read", "success", ADM_API_METER_NAME).incr();
                return bidMeta.getAdm();
            }
            if (ex != null) {
                if (ex instanceof TimeoutException) {
                    metrics.spannerOperationCount(networkId.toString(), "read", "timeout", ADM_API_METER_NAME).incr();
                } else {
                    metrics.spannerOperationCount(networkId.toString(), "read", "failed", ADM_API_METER_NAME).incr();
                }
            }
            return null;
        });
    }
}
