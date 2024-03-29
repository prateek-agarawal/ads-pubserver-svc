package com.abm.pubserver.scheduler.job;


import com.abm.pubserver.scheduler.PubServerScheduler;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

@Slf4j
public class SpannerEvictionSchedulerJob implements Job {

    @Override
    public void execute(JobExecutionContext context) {
        SchedulerContext schedulerContext;
        try {
            schedulerContext = context.getScheduler().getContext();
        } catch (SchedulerException e) {
            log.error("Exception during getting scheduler context for {}. ", getClass(), e);
            return;
        }

        if (schedulerContext == null) {
            log.error("Cannot get scheduler context properly...");
            return;
        }

        SpannerRepository spannerRepository = (SpannerRepository) schedulerContext.get(PubServerScheduler.SPANNER_REPOSITORY_KEY);

        try {
            spannerRepository.evictExpiredBidMeta().handle((records, ex) -> {
                if (records != null) {
                    log.info("{} rows were evicted from abm-bid-meta table", records);
                }
                if (ex != null) {
                    log.error("Unable to evict expired BidMeta via scheduler: {}", ex.getMessage());
                }
                return null;
            });
        } catch (Exception e) {
            log.warn("Unable to evict expired BidMeta via scheduler: {}", e.getMessage());
        }
    }
}
