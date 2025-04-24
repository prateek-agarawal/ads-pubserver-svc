package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.cache.BidCacheV2;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.ABM_ADM_API;
import static com.abm.pubserver.constants.Constants.CONTEXT_PUBSERVER;
import static com.abm.pubserver.constants.Constants.EMPTY_QUERY_PARAMS;

/**
 * This class provides an API endpoint to fetch abm format ADM for ABM Player.
 */
// URL format: https://ams.king.com/pserver/v1/abm_adm?aid=${AID}&nid=${NID}&bid=${BID}&idx=${IDX}
@Slf4j
@Path("/v1/abm_adm")
@Produces(MediaType.APPLICATION_JSON)
public class AbmAdmResource {

    private final BidCache bidCache;
    private final BidCacheV2 bidCacheV2;
    private final CacheableMetrics metrics;
    private final SpannerRepository spannerRepository;

    @Inject
    public AbmAdmResource(CacheableMetrics metrics,
                          BidCache bidCache, BidCacheV2 bidCacheV2,
                          SpannerRepository spannerRepository) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.bidCacheV2 = bidCacheV2;
        this.spannerRepository = spannerRepository;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public CompletableFuture<String> getAbmAdm(@QueryParam("aid") Long auctionId, @QueryParam("nid") Integer networkId, @QueryParam("bid") String bidCacheKeyStr, @QueryParam("idx") @DefaultValue("-1") Integer index) {
        metrics.apiRequestCount(ABM_ADM_API, networkId, null).incr();

        if (auctionId == null || networkId == null || bidCacheKeyStr == null || bidCacheKeyStr.trim().isEmpty()) {
            metrics.failResponseCount(EMPTY_QUERY_PARAMS, networkId, null).incr();
            return CompletableFuture.completedFuture("");
        }
        BidCacheKey bidCacheKey = new BidCacheKey(bidCacheKeyStr);

        if (index != -1) {
            return abmAdmByIndex(auctionId, networkId, bidCacheKey, index);
        }
        return abmAdm(auctionId, networkId, bidCacheKey);
    }

    private CompletableFuture<String> abmAdm(Long auctionId, Integer networkId, BidCacheKey bidCacheKey) {
        return bidCache.getBid(bidCacheKey).thenCombineAsync(loadFromSpanner(auctionId), (bid, abmFormatAdm) -> {
            if (abmFormatAdm != null) {
                log.debug("Retrieved abm format from spanner: {}", abmFormatAdm);
                if (bid != null) {
                    bid.setLoaded(true);
                    if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                        bid.setExpireTimestamp(bid.getExpireTimestamp() + 5000);
                    }
                    bidCache.setBid(bidCacheKey, bid);
                }
                return abmFormatAdm + "\0";
            }
            metrics.failResponseCount("null_abm_adm", networkId, null).incr();
            log.error("Null abm format for auctionId: {}, bidCacheKey:{} and networkId:{}", auctionId, bidCacheKey.getKey(), networkId);
            return "";
        }).exceptionally(ex -> {
            if (ex != null) {
                metrics.failResponseCount(ABM_ADM_API, networkId, null).incr();
                log.error("Error getting abm format, auctionId:{}, bidCacheKey:{}", auctionId, bidCacheKey, ex);
            }
            return "";
        });
    }

    private CompletableFuture<String> abmAdmByIndex(Long auctionId, Integer networkId, BidCacheKey bidCacheKey, Integer index) {
        return bidCacheV2.getBid(bidCacheKey, index).thenCombineAsync(loadFromSpanner(auctionId), (bid, abmFormatAdm) -> {
            if (abmFormatAdm != null) {
                log.debug("Retrieved abm format from spanner: {}", abmFormatAdm);
                if (bid != null) {
                    bid.setLoaded(true);
                    if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                        bid.setExpireTimestamp(bid.getExpireTimestamp() + 5000);
                    }
                    bidCacheV2.setBidWithExpire(bidCacheKey, bid, CONTEXT_PUBSERVER);
                }
                return abmFormatAdm + "\0";
            }
            metrics.failResponseCount("null_abm_adm", networkId, null).incr();
            log.error("Null abm format for auctionId: {}, bidCacheKey:{} and networkId:{}", auctionId, bidCacheKey.getKey(), networkId);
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
        metrics.spannerOperationCount("abm_adm", "read", "read", ABM_ADM_API).incr();
        return spannerRepository.getAbmFormatAdm(auctionId).handle((abmFormatAdm, ex) -> {
            metrics.spannerOperationProcessingTime("abm_adm", "read").sample(System.nanoTime() - startTime);
            if (abmFormatAdm != null) {
                metrics.spannerOperationCount("abm_adm", "read", "success", ABM_ADM_API).incr();
                return abmFormatAdm;
            }
            if (ex != null) {
                metrics.spannerOperationCount("abm_adm", "read", "failed", ABM_ADM_API).incr();
            }
            return null;
        });
    }
}
