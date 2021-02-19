package com.abm.pubserver.net;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;

@MeterPath("executors")
public interface ABMExecutorMeters {

    Counter abmRejectedExecutionCount(@Name("executor") String executorId);

}
