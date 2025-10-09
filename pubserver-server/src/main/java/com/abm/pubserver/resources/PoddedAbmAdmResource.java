package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCacheV2;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import com.google.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.PD_ADM_API;

/**
 * This class provides an API endpoint to fetch abm format ADM for ABM Player.
 */
// URL format: https://ams.king.com/pserver/v1/abm_adm?aid=${AID}&nid=${NID}&bid=${BID}&idx=${IDX}
@Slf4j
@Path("/v1/pd_adm")
@Produces(MediaType.APPLICATION_JSON)
public class PoddedAbmAdmResource {
    private static final String PODDED_DISPLAY_ADM_COLUMN = "podded_display_adm";

    private final BidCacheV2 bidCacheV2;
    private final CacheableMetrics metrics;
    private final SpannerRepository spannerRepository;

    @Inject
    public PoddedAbmAdmResource(CacheableMetrics metrics,
                                BidCacheV2 bidCacheV2,
                                SpannerRepository spannerRepository) {
        this.metrics = metrics;
        this.bidCacheV2 = bidCacheV2;
        this.spannerRepository = spannerRepository;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public CompletableFuture<String> getAbmAdm(@QueryParam("aid") Long auctionId, @QueryParam("bidxs") String bidCacheKeyStr) {
        metrics.apiRequestCount(PD_ADM_API, null, null).incr();

        if (auctionId == null || bidCacheKeyStr == null || bidCacheKeyStr.trim().isEmpty()) {
            metrics.failResponseCount(PD_ADM_API, null, null).incr();
            return CompletableFuture.completedFuture("");
        }
        List<CompletableFuture<Boolean>> futures = new ArrayList<>();
        String[] bidxs = StringUtils.split(bidCacheKeyStr, ",");
        for (String bidx : bidxs) {
            String[] split = StringUtils.split(bidx, ":");
            BidCacheKey bidCacheKey = new BidCacheKey(split[0]);
            List<Integer> indexList = new ArrayList<>();
            for (int i = 1; i < split.length; i++) {
                indexList.add(Integer.parseInt(split[i]));
            }
            futures.add(bidCacheV2.getBids(bidCacheKey, indexList).thenCompose(bids -> {
                if (CollectionUtils.isNotEmpty(bids)) {
                    for (Bid bid : bids) {
                        bid.setLoaded(true);
                    }
                    return bidCacheV2.setBids(bidCacheKey, bids);
                }
                return CompletableFuture.completedFuture(true);
            }));
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).thenCompose(v -> loadFromSpanner(auctionId));
    }

    private CompletableFuture<String> loadFromSpanner(Long auctionId) {
        long startTime = System.nanoTime();
        metrics.spannerOperationCount("abm_adm", "read", "read", PD_ADM_API).incr();
        return spannerRepository.getAdm(auctionId, PODDED_DISPLAY_ADM_COLUMN).handle((abmFormatAdm, ex) -> {
            metrics.spannerOperationProcessingTime("abm_adm", "read").sample(System.nanoTime() - startTime);
            if (abmFormatAdm != null) {
                metrics.spannerOperationCount("abm_adm", "read", "success", PD_ADM_API).incr();
                return abmFormatAdm;
            }
            if (ex != null) {
                metrics.spannerOperationCount("abm_adm", "read", "failed", PD_ADM_API).incr();
            }
            return null;
        });
    }
}
