package com.abm.pubserver.resources;

import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;

import com.google.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static com.abm.pubserver.constants.Constants.MEDIA_API_METER_NAME;
import static com.abm.pubserver.resources.VastResource.decodeBuffer;

/**
 * This class provides an API endpoint to fetch adm for a AdMob and ABM Flight.
 */
//  URL format: https://ams.king.com/pserver/v1/media?aid=${AUCTION_ID}&nid=${NETWORK_ID}&idx=${INDEX};
@Slf4j
@Path("/v1/media")
@Produces(MediaType.TEXT_HTML)
public class MediaResource {

    private final CacheableMetrics metrics;
    private final SpannerRepository spannerRepository;

    @Inject
    public MediaResource(CacheableMetrics metrics,
                         SpannerRepository spannerRepository) {
        this.metrics = metrics;
        this.spannerRepository = spannerRepository;
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public CompletableFuture<String> getMedia(@QueryParam("aid") Long auctionId, @QueryParam("nid") Integer networkId, @QueryParam("idx") Integer index) {
        metrics.apiRequestCount(MEDIA_API_METER_NAME, networkId, null).incr();

        //Choose the spanner endpoint to read from based on the index
        long startTime = System.nanoTime();
        metrics.spannerOperationCount(networkId.toString(), "read", "read", MEDIA_API_METER_NAME).incr();
        CompletableFuture<ByteBuffer> admFuture = spannerRepository.getMedia(auctionId, networkId, index).handle((media, ex) -> {
            metrics.spannerOperationProcessingTime(networkId.toString(), "read").sample(System.nanoTime() - startTime);
            if (media != null) {
                metrics.spannerOperationCount(networkId.toString(), "read", "success", MEDIA_API_METER_NAME).incr();
                return media;
            }
            if (ex != null) {
                if (ex instanceof TimeoutException) {
                    metrics.spannerOperationCount(networkId.toString(), "read", "timeout", MEDIA_API_METER_NAME).incr();
                } else {
                    metrics.spannerOperationCount(networkId.toString(), "read", "failed", MEDIA_API_METER_NAME).incr();
                }
            }
            return null;
        });

        return admFuture.handleAsync((byteBuffer, ex) -> {
            try {
                if (byteBuffer != null) {
                    String decodedAdm = decodeBuffer(byteBuffer);
                    log.debug("Retrieved decoded adm from repository: {}", decodedAdm);
                    return decodedAdm;
                } else {
                    metrics.failResponseCount("null_bid_meta", networkId, null).incr();
                    log.debug("Null bidMeta for {} {} {}", auctionId, networkId, index);
                }
                if (ex != null) {
                    metrics.failResponseCount(MEDIA_API_METER_NAME, networkId, null).incr();
                    log.error("Error getting adm, auctionId:{}, networkId:{}, index:{}", auctionId, networkId, index, ex);
                }
            } catch (Exception e) {
                metrics.failResponseCount("adm_error", networkId, null).incr();
                log.error("Adm resource error", e);
            }
            return "";
        });
    }
}
