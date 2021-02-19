package com.abm.pubserver.net;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

public class ABMRejectedExecutionHandler implements RejectedExecutionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ABMRejectedExecutionHandler.class);

    private final ABMExecutorMeters meters;
    private final String executorId;

    public ABMRejectedExecutionHandler(ABMExecutorMeters meters, String executorId){
        this.meters = meters;
        this.executorId = executorId;
    }

    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
        meters.abmRejectedExecutionCount(executorId).incr();
        LOGGER.error("Task rejected from executor {}, active count {}, queue size {} ",
                executorId, executor.getActiveCount(), executor.getQueue().size());
    }
}
