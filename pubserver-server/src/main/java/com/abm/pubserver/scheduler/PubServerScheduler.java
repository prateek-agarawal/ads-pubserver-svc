package com.abm.pubserver.scheduler;

import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.scheduler.job.BeaconConfigSchedulerJob;
import com.abm.pubserver.scheduler.job.MediationConfigSchedulerJob;
import com.abm.pubserver.scheduler.job.SpannerEvictionSchedulerJob;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshService;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshService;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.king.pflight.config.StaticConfig;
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
public class PubServerScheduler {

    private AdsPubServerConfig adsPubServerConfig;

    private BeaconConfigRefreshService beaconConfigRefreshService;
    public static final String BEACON_CONFIG_JOB_NAME = "ads-beacon-job";
    public static final String BEACON_CONFIG_TRIGGER = "ads-beacon-trigger";
    public static final String BEACON_CONFIG_GROUP = "adspubserver-bc";
    public static final String BEACON_CONFIG_REFRESH_SERVICE_KEY = "bc-refresh";
    private static final JobKey BEACON_CONFIG_JOB_KEY = new JobKey(BEACON_CONFIG_JOB_NAME, BEACON_CONFIG_GROUP);

    private MediationConfigRefreshService mediationConfigRefreshService;
    public static final String MEDCONF_JOB_NAME = "ads-mc-job";
    public static final String MEDCONF_TRIGGER = "ads-mc-trigger";
    public static final String MEDCONF_GROUP = "adspubserver-mc";
    public static final String MEDCONF_REFRESH_SERVICE_KEY = "mc-refresh";
    private static final JobKey MEDCONF_JOB_KEY = new JobKey(MEDCONF_JOB_NAME, MEDCONF_GROUP);

    private SpannerRepository spannerRepository;
    public static final String SPANENRCONF_JOB_NAME = "ads-spanner-job";
    public static final String SPANENRCONF_TRIGGER = "ads-spanner-trigger";
    public static final String SPANENRCONF_GROUP = "adspubserver-spanner";
    public static final String SPANNER_REPOSITORY_KEY = "spanner-repo";
    private static final JobKey SPANENRCONF_JOB_KEY = new JobKey(SPANENRCONF_JOB_NAME, SPANENRCONF_GROUP);

    private Scheduler scheduler;

    @Inject
    public PubServerScheduler(BeaconConfigRefreshService beaconConfigRefreshService,
                              MediationConfigRefreshService mediationConfigRefreshService,
                              SpannerRepository spannerRepository,
                              StaticConfig staticConfig) throws SchedulerException {
        this.beaconConfigRefreshService = beaconConfigRefreshService;
        this.mediationConfigRefreshService =  mediationConfigRefreshService;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);

        this.spannerRepository = spannerRepository;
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

        //TODO refactor + clean up + remove constants
        doSchedule("Beacon Config", BEACON_CONFIG_JOB_KEY, this.adsPubServerConfig.isBeaconConfSchedulerOn(),
                this.adsPubServerConfig.getBeaconConfCronExpression(), BeaconConfigSchedulerJob.class, BEACON_CONFIG_TRIGGER,
                BEACON_CONFIG_GROUP, BEACON_CONFIG_REFRESH_SERVICE_KEY, this.beaconConfigRefreshService);

        doSchedule("Mediation Config", MEDCONF_JOB_KEY, this.adsPubServerConfig.isMedConfSchedulerOn(),
                this.adsPubServerConfig.getMedConfCronExpression(), MediationConfigSchedulerJob.class, MEDCONF_TRIGGER,
                MEDCONF_GROUP, MEDCONF_REFRESH_SERVICE_KEY, this.mediationConfigRefreshService);

        doSchedule("Spanner Config", SPANENRCONF_JOB_KEY, this.adsPubServerConfig.isSpannerEvictionSchedulerOn(),
                this.adsPubServerConfig.getSpannerEvictionCronExpression(), SpannerEvictionSchedulerJob.class, SPANENRCONF_TRIGGER,
                SPANENRCONF_GROUP, SPANNER_REPOSITORY_KEY, this.spannerRepository);

        if (scheduler.getContext().size() > 0) {
            scheduler.start();
        } else {
            log.error("No job is running on publisher server scheduler");
        }
    }

}
