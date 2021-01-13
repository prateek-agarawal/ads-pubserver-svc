package com.abm.beacon.scheduler;

import com.abm.beacon.config.AdsBeaconServerConfig;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import com.king.pflight.core.config.StaticConfig;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronScheduleBuilder;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;

import javax.inject.Inject;

/*
 * (c) abm.com Ltd 2020
 */

@Slf4j
public class BeaconScheduler {

    private AdsBeaconServerConfig adsBeaconServerConfig;

    private BeaconConfigRefreshService beaconDefinitionsRefreshService;
    public static final String BEACON_SERVER_JOB_NAME = "abs-job";
    public static final String BEACON_SERVER_TRIGGER = "abs-trigger";
    public static final String BEACON_SERVER_GROUP = "adsbeaconserver-mc";
    public static final String BEACON_SERVER_REFRESH_SERVICE_KEY = "abs-refresh";
    private static final JobKey BEACON_SERVER_JOB_KEY = new JobKey(BEACON_SERVER_JOB_NAME, BEACON_SERVER_GROUP);

    private Scheduler scheduler;

    @Inject
    public BeaconScheduler(BeaconConfigRefreshService beaconDefinitionsRefreshService,
                           StaticConfig staticConfig) throws SchedulerException {
        this.beaconDefinitionsRefreshService = beaconDefinitionsRefreshService;
        this.adsBeaconServerConfig = staticConfig.get("adsbeaconserver", AdsBeaconServerConfig.class);

        this.scheduler = StdSchedulerFactory.getDefaultScheduler();
    }

    private void doSchedule(String jobName, JobKey jobKey, boolean isScheduled, String cronExpression,
                            Class<? extends Job> jobClass, String triggerName, String triggerGroup,
                            String serviceKey, Object serviceObject) throws SchedulerException {
        if (isScheduled) {
            log.info("***** " + jobName + " scheduler job is enabled *****");
            validate(cronExpression);

            JobDetail jobDetail = JobBuilder.newJob(jobClass).withIdentity(jobKey).build();
            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerName, triggerGroup)
                    .startNow()
                    .withSchedule(CronScheduleBuilder.cronSchedule(cronExpression))
                    .build();
            this.scheduler.scheduleJob(jobDetail, trigger);
            this.scheduler.getContext().putIfAbsent(serviceKey, serviceObject);
        } else {
            log.info("***** " + jobName + " scheduler job is disabled *****");
        }
    }

    public static void validate(String cronExpression) {
        try {
            CronScheduleBuilder.cronSchedule(cronExpression);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void run() throws SchedulerException {

        doSchedule("Beacon Config", BEACON_SERVER_JOB_KEY, this.adsBeaconServerConfig.isSchedulerOn(),
                this.adsBeaconServerConfig.getCronExpression(), BeaconServerSchedulerJob.class, BEACON_SERVER_TRIGGER,
                BEACON_SERVER_GROUP, BEACON_SERVER_REFRESH_SERVICE_KEY, this.beaconDefinitionsRefreshService);

        if (scheduler.getContext().size() > 0) {
            scheduler.start();
        } else {
            log.warn("No job is running on beacon server scheduler");
        }
    }

}
