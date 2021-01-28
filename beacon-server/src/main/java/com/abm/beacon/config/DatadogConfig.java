package com.abm.beacon.config;

import com.abm.beacon.meters.DataDogMeterLogger;
import com.timgroup.statsd.StatsDClientErrorHandler;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Getter
public class DatadogConfig {

    private final Logger LOGGER = LoggerFactory.getLogger(DataDogMeterLogger.class);

    private String prefix;
    private String hostname;
    private int port;

    private final String[] constantTags = {};
    private final StatsDClientErrorHandler errorHandler = exception -> LOGGER.error(exception.getMessage(), exception);
}
