package com.abm.beacon.scheduler.job;


import com.abm.beacon.scheduler.BeaconScheduler;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import com.abm.beacon.scheduler.service.MediationConfigRefreshService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

@Slf4j
public class MediationConfigSchedulerJob implements Job {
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

        MediationConfigRefreshService mediationConfigRefreshService = (MediationConfigRefreshService) schedulerContext.get(BeaconScheduler.MEDCONF_REFRESH_SERVICE_KEY);

        try {
            mediationConfigRefreshService.refreshAppSetupView();
        } catch (Exception e) {
            log.warn("Unable to refresh appSetup cache via scheduler: {}", e.getMessage());
        }
    }
}