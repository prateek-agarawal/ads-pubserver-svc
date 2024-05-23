package com.abm.pubserver.resources;

import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.king.pflight.config.StaticConfig;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.ADM_API_METER_NAME;
import static com.abm.pubserver.resources.VastResource.decodeBuffer;

/**
 * Created by oleg.zhmak on 08.08.2023.
 */
@Slf4j
@Path("/v1/adm")
@Produces(MediaType.TEXT_PLAIN)
public class AdmResource {

    private final CacheableMetrics metrics;
    private final BidRepository bidRepository;
    private final SpannerRepository spannerRepository;
    private final AdsPubServerConfig adsPubServerConfig;

    @Inject
    public AdmResource(CacheableMetrics metrics,
                       BidRepository bidRepository,
                       SpannerRepository spannerRepository,
                       StaticConfig staticConfig) {
        this.metrics = metrics;
        this.bidRepository = bidRepository;
        this.spannerRepository = spannerRepository;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public CompletableFuture<String> getAdm(@QueryParam("key") String bidCacheKey, @QueryParam("aid") Long auctionId, @QueryParam("nid") Integer networkId) {
        metrics.apiRequestCount(ADM_API_METER_NAME, networkId, null).incr();

        return loadAdm(bidCacheKey, auctionId, networkId).handleAsync((byteBuffer, ex) -> {
            try {
                if (byteBuffer != null) {
                    String decodedAdm = decodeBuffer(byteBuffer);
                    log.debug("Retrieved decoded adm from repository: {}", decodedAdm);
                    return decodedAdm;
                } else {
                    metrics.failResponseCount("null_bid_meta", networkId, null).incr();
                    log.error("Null bidMeta for {}", bidCacheKey);
                }
                if (ex != null) {
                    metrics.failResponseCount(ADM_API_METER_NAME, networkId, null).incr();
                    log.error("Error getting adm, bidCacheKey:{}, auctionId:{}, networkId:{}", bidCacheKey, auctionId, networkId, ex);
                }
            } catch (Exception e) {
                metrics.failResponseCount("adm_error", networkId, null).incr();
                log.error("Adm resource error", e);
            }
            return "";
        });
    }

    public CompletableFuture<ByteBuffer> loadAdm(String bidCacheKey, Long auctionId, Integer networkId) {
        CompletableFuture<ByteBuffer> future = CompletableFuture.completedFuture(null);
        if (bidCacheKey != null && auctionId != null && networkId != null) {
            for (BidMetaStorage bidMetaStorage : adsPubServerConfig.getReadBidMetaFrom()) {
                if (bidMetaStorage == BidMetaStorage.SPANNER) {
                    future = future.thenCompose(bidMeta -> {
                        if (bidMeta == null) {
                            return loadFromSpanner(auctionId, networkId);
                        }
                        return CompletableFuture.completedFuture(bidMeta);
                    });
                } else if (bidMetaStorage == BidMetaStorage.BIGTABLE) {
                    future = future.thenCompose(bidMeta -> {
                        if (bidMeta == null) {
                            return loadFromBigTable(bidCacheKey, networkId);
                        }
                        return CompletableFuture.completedFuture(bidMeta);
                    });
                }
            }
        } else if (auctionId != null && networkId != null) {
            future = future.thenCompose(bidMeta -> {
                if (bidMeta == null) {
                    return loadFromSpanner(auctionId, networkId);
                }
                return CompletableFuture.completedFuture(bidMeta);
            });
        } else {
            future = future.thenCompose(bidMeta -> {
                if (bidMeta == null) {
                    return loadFromBigTable(bidCacheKey, networkId != null ? networkId : 0);
                }
                return CompletableFuture.completedFuture(bidMeta);
            });
        }
        return future;
    }

    private CompletableFuture<ByteBuffer> loadFromSpanner(Long auctionId, Integer networkId) {
        long startTime = System.nanoTime();
        metrics.spannerOperationCount(networkId.toString(), "read", "read").incr();
        return spannerRepository.getBidMeta(auctionId, networkId).handle((bidMeta, ex) -> {
            metrics.spannerOperationProcessingTime(networkId.toString(), "read").sample(System.nanoTime() - startTime);
            if (bidMeta != null) {
                metrics.spannerOperationCount(networkId.toString(), "read", "success").incr();
                return bidMeta.getAdm();
            }
            if (ex != null) {
                metrics.spannerOperationCount(networkId.toString(), "read", "failed").incr();
            }
            return null;
        });
    }

    private CompletableFuture<ByteBuffer> loadFromBigTable(String bidCacheKey, Integer networkId) {
        long startTime = System.nanoTime();
        metrics.bigtableOperationCount(networkId.toString(), "read", "read").incr();
        return bidRepository.getAdm(bidCacheKey).handle((resp, ex) -> {
            metrics.bigtableOperationProcessingTime(networkId.toString(), "read").sample(System.nanoTime() - startTime);
            if (resp != null) {
                metrics.bigtableOperationCount(networkId.toString(), "read", "success").incr();
                return ByteBuffer.wrap(resp.getBytes(StandardCharsets.UTF_8));
            }
            if (ex != null) {
                metrics.bigtableOperationCount(networkId.toString(), "read", "failed").incr();
            }
            return null;
        });
    }
}
