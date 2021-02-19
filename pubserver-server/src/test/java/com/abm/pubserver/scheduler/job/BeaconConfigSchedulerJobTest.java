package com.abm.pubserver.scheduler.job;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerContext;
import org.quartz.SchedulerException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BeaconConfigSchedulerJobTest {

    private static JobExecutionContext jobExecutionContext;
    private static Scheduler scheduler;
    private static BeaconConfigSchedulerJob beaconConfigSchedulerJob;

    @BeforeEach
    public void setup() {
        jobExecutionContext = mock(JobExecutionContext.class);
        scheduler = mock(Scheduler.class);

        beaconConfigSchedulerJob = new BeaconConfigSchedulerJob();
    }

    @Test
    public void testExecute() throws SchedulerException {
        when(jobExecutionContext.getScheduler()).thenReturn(scheduler);
        when(scheduler.getContext()).thenReturn(new SchedulerContext());
        beaconConfigSchedulerJob.execute(jobExecutionContext);
        verify(jobExecutionContext).getScheduler();
        verify(scheduler).getContext();
    }

    @Test
    public void testExecuteWithException() {
        assertThrows(NullPointerException.class, () -> {
            when(jobExecutionContext.getScheduler()).thenReturn(null);
            beaconConfigSchedulerJob.execute(jobExecutionContext);
            verify(jobExecutionContext).getScheduler();
        });
    }
}
