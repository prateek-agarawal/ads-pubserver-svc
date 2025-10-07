package com.abm.pubserver.scheduler;

import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.scheduler.job.MediationConfigSchedulerJob;
import com.abm.pubserver.scheduler.job.SpannerEvictionSchedulerJob;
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

import com.google.inject.Inject;

/*
 * (c) abm.com Ltd 2020
 */

@Slf4j
public class PubServerScheduler {

    private AdsPubServerConfig adsPubServerConfig;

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
    public PubServerScheduler(MediationConfigRefreshService mediationConfigRefreshService,
                              SpannerRepository spannerRepository,
                              StaticConfig staticConfig) throws SchedulerException {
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
