package com.abm.pubserver.scheduler.job;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class MediationConfigSchedulerJobTest {

    private static JobExecutionContext jobExecutionContext;
    private static Scheduler scheduler;
    private static MediationConfigSchedulerJob mediationConfigSchedulerJob;

    @BeforeEach
    public void setup() {
        jobExecutionContext = mock(JobExecutionContext.class);
        scheduler = mock(Scheduler.class);

        mediationConfigSchedulerJob = new MediationConfigSchedulerJob();
    }

    @Test
    public void testExecute() throws SchedulerException {
        when(jobExecutionContext.getScheduler()).thenReturn(scheduler);
        when(scheduler.getContext()).thenReturn(new SchedulerContext());
        mediationConfigSchedulerJob.execute(jobExecutionContext);
        verify(jobExecutionContext).getScheduler();
        verify(scheduler).getContext();
    }

    @Test
    public void testExecuteWithException() {
        assertThrows(NullPointerException.class, () -> {
            when(jobExecutionContext.getScheduler()).thenReturn(null);
            mediationConfigSchedulerJob.execute(jobExecutionContext);
            verify(jobExecutionContext).getScheduler();
        });
    }
}
