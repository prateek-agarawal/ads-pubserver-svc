package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.ABM_ADM_API;
import static com.abm.pubserver.constants.Constants.EMPTY_QUERY_PARAMS;

/**
 * Created by oleg.zhmak on 08.08.2023.
 */
@Slf4j
@Path("/v1/abm_adm")
@Produces(MediaType.APPLICATION_JSON)
public class AbmAdmResource {

    private final BidCache bidCache;
    private final CacheableMetrics metrics;
    private final SpannerRepository spannerRepository;

    @Inject
    public AbmAdmResource(CacheableMetrics metrics,
                          BidCache bidCache,
                          SpannerRepository spannerRepository) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.spannerRepository = spannerRepository;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public CompletableFuture<String> getAbmAdm(@QueryParam("aid") Long auctionId, @QueryParam("nid") Integer networkId, @QueryParam("bid") String bidCacheKeyStr) {
        metrics.apiRequestCount(ABM_ADM_API, networkId, null).incr();

        if (auctionId == null || networkId == null || bidCacheKeyStr == null || bidCacheKeyStr.trim().isEmpty()) {
            metrics.failResponseCount(EMPTY_QUERY_PARAMS, networkId, null).incr();
            return CompletableFuture.completedFuture("");
        }

        BidCacheKey bidCacheKey = new BidCacheKey(bidCacheKeyStr);
        return bidCache.getBid(bidCacheKey).thenCombineAsync(loadFromSpanner(auctionId), (bid, abmFormatAdm) -> {
            if (abmFormatAdm != null) {
                log.debug("Retrieved abm format from spanner: {}", abmFormatAdm);
                if(bid != null) {
                    bid.setLoaded(true);
                    if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                        bid.setExpireTimestamp(bid.getExpireTimestamp() + 5000);
                    }
                    bidCache.setBid(bidCacheKey, bid);
                }
                return abmFormatAdm + "\0";
            }
            metrics.failResponseCount("null_abm_adm", networkId, null).incr();
            log.error("Null abm format for auctionId: {}, bidCacheKey:{} and networkId:{}", auctionId, bidCacheKeyStr, networkId);
            return "";
        }).exceptionally(ex -> {
            if (ex != null) {
                metrics.failResponseCount(ABM_ADM_API, networkId, null).incr();
                log.error("Error getting abm format, auctionId:{}, bidCacheKey:{}", auctionId, bidCacheKey, ex);
            }
            return "";
        });
    }

    private CompletableFuture<String> loadFromSpanner(Long auctionId) {
        long startTime = System.nanoTime();
        metrics.spannerOperationCount("abm_adm", "read", "read").incr();
        return spannerRepository.getAbmFormatAdm(auctionId).handle((abmFormatAdm, ex) -> {
            metrics.spannerOperationProcessingTime("abm_adm", "read").sample(System.nanoTime() - startTime);
            if (abmFormatAdm != null) {
                metrics.spannerOperationCount("abm_adm", "read", "success").incr();
                return abmFormatAdm;
            }
            if (ex != null) {
                metrics.spannerOperationCount("abm_adm", "read", "failed").incr();
            }
            return null;
        });
    }
}
