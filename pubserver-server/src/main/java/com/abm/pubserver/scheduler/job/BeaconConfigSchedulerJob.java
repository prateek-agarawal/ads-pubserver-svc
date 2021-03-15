package com.abm.pubserver.scheduler.job;


import com.abm.pubserver.scheduler.PubServerScheduler;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

@Slf4j
public class BeaconConfigSchedulerJob implements Job {
    @Override
    public void execute(JobExecutionContext context) {
        SchedulerContext schedulerContext = null;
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

        BeaconConfigRefreshService beaconDefinitionsRefreshService = (BeaconConfigRefreshService) schedulerContext.get(PubServerScheduler.BEACON_CONFIG_REFRESH_SERVICE_KEY);

        try {
            beaconDefinitionsRefreshService.refreshBeaconConfigView();
        } catch (Exception e) {
            log.warn("Unable to refresh beacon config cache via scheduler: {}", e.getMessage());
        }
    }
}