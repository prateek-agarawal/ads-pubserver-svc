package com.abm.pubserver.resources;

import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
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

    @Inject
    public AdmResource(CacheableMetrics metrics,
                       BidRepository bidRepository) {
        this.metrics = metrics;
        this.bidRepository = bidRepository;
    }

    @GET
    public CompletableFuture<String> getAdm(@QueryParam("key") String key) {
        metrics.apiRequestCount(ADM_API_METER_NAME).incr();
        return bidRepository.getAdm(key).handle((resp, ex) -> {
            if (resp != null) {
                ByteBuffer admByteBuffer = ByteBuffer.wrap(resp.getBytes(StandardCharsets.UTF_8));
                String decodedAdm = decodeBuffer(admByteBuffer);
                log.debug("Retrieved decoded adm from repository: {}", decodedAdm);
                return decodedAdm;
            }
            if (ex != null) {
                metrics.failResponseCount(ADM_API_METER_NAME).incr();
                log.warn("Error getting adm, key:{}", key, ex);
            }
            return "";
        });
    }
}
