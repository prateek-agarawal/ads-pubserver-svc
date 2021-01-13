package com.abm.beacon.scheduler;


import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

@Slf4j
public class BeaconServerSchedulerJob implements Job {
    @Override
    public void execute(JobExecutionContext context) {
        SchedulerContext schedulerContext = null;
        try {
            schedulerContext = context.getScheduler().getContext();
        } catch (SchedulerException e) {
            log.error("Exception happens during getting scheduler context for {}. ", getClass(), e);
            return;
        }

        if (schedulerContext == null) {
            log.error("Cannot get scheduler context properly...");
            return;
        }

        BeaconConfigRefreshService beaconDefinitionsRefreshService = (BeaconConfigRefreshService) schedulerContext.get(BeaconScheduler.BEACON_SERVER_REFRESH_SERVICE_KEY);

        try {
            beaconDefinitionsRefreshService.refreshBeaconConfigView();
        } catch (Exception e) {
            log.warn("Unable to refresh beacon config cache via scheduler: {}", e.getMessage());
        }
    }
}