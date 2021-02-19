package com.abm.pubserver.bridgesvc;


import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.net.KingHttpResponse;
import com.abm.pubserver.config.TrackingConfig;
import com.abm.pubserver.meters.AdsBeaconMeterApi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Inject;
import com.king.metrics.metering.Counter;
import com.king.pflight.core.config.StaticConfig;
import com.king.pflight.core.executor.ExecutorManager;
import com.king.pflight.core.executor.TaskExecutor;
import com.king.pflight.http.jsonrpc.JsonRpcResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

public class BeaconServerEventTracker {
    // Constants
    private static final Gson GSON = new GsonBuilder().create();
    private static final Logger logger = LoggerFactory.getLogger(BeaconServerEventTracker.class);
    private final Type ListOfJsonResponseType = new TypeToken<List<JsonRpcResponse>>() {
    }.getType();
    private static AtomicInteger taskId = new AtomicInteger();
    // Constructor params
    private boolean isShutdown;
    private int baseSleepTime;
    private AtomicInteger backoffTime;
    private final BridgeServiceQueue eventQueue;
    private final EventTrackingUtil trackingUtil;
    private final TaskExecutor taskExecutor;
    // Meters
    private final Counter eventLogSuccessCnt;
    private final Counter eventLogFailureCnt;
    private final Counter bridgeSvcFailedCallCnt;
    private final Counter bridgeSvcSuccessCallCnt;

    @Inject
    public BeaconServerEventTracker(StaticConfig staticConfig, ExecutorManager executorManager,
                                    EventTrackingUtil eventTrackingUtil, AdsBeaconMeterApi meterApi) {
        TrackingConfig trackingConfig = staticConfig.get("tracking", TrackingConfig.class);
        this.baseSleepTime = trackingConfig.getBaseSleepTime();
        this.backoffTime = new AtomicInteger(baseSleepTime);
        this.trackingUtil = eventTrackingUtil;
        this.isShutdown = false;
        // Event Queue
        this.eventQueue = new BridgeServiceQueue(trackingConfig, meterApi);
        // Task Executor
        String executorId = "eventtracker-longrunning-" + taskId.getAndIncrement();
        this.taskExecutor = executorManager.createTaskExecutor(executorId).poolSize(trackingConfig.getTrackerPoolSize()).build();
        // Meters
        this.eventLogSuccessCnt = meterApi.bridgeSvcSuccessResponseCount();
        this.eventLogFailureCnt = meterApi.bridgeSvcFailedResponseCount();
        this.bridgeSvcFailedCallCnt = meterApi.bridgeSvcCallFailedCount();
        this.bridgeSvcSuccessCallCnt = meterApi.bridgeSvcSuccessCount();
    }

    public void startQueueProcessor() {
        this.taskExecutor.submit((Runnable) () -> {
            List<BridgeServiceRequest> requests = new ArrayList<>();
            while (!isShutdown) {
                try {
                    if (backoffTime.get() > baseSleepTime) {
                        logger.info("in backoff mode, bridge svc calls delayed till {} ms", backoffTime.get());
                    }
                    Thread.sleep(backoffTime.get());
                } catch (Exception e) {
                    logger.error("Event Tracker Thread was interrupted and failed to sleep." + e.getMessage());
                }
                if (!eventQueue.isEmpty()) {
                    handleQueue(requests);
                }
            }
        });
    }

    private void handleQueue(List<BridgeServiceRequest> requests) {
        try {
            requests.clear();
            eventQueue.pollMultiple(requests);
            if (!requests.isEmpty()) {
                CompletableFuture<KingHttpResponse> futureResponse = trackingUtil.sendRequest(requests);
                futureResponse.thenAccept(response -> {
                    if (response == null || response.getStatus() != 200) {
                        bridgeSvcFailedCallCnt.incr();
                        for (BridgeServiceRequest request : requests) {
                            queueRequest(request);
                        }
                        // Updating the sleep time.
                        if (backoffTime.get() < 300)
                            backoffTime.set(backoffTime.get() * 2);
                        else
                            backoffTime.set(baseSleepTime);
                    } else {
                        if (backoffTime.get() > baseSleepTime) {
                            backoffTime.set(baseSleepTime);
                        }
                        bridgeSvcSuccessCallCnt.incr();
                        List<JsonRpcResponse> jsonResponses = GSON.fromJson(response.getBody(), ListOfJsonResponseType);
                        Iterator<JsonRpcResponse> responseIterator = jsonResponses.iterator();
                        Iterator<BridgeServiceRequest> requestIterator = requests.iterator();
                        while (responseIterator.hasNext() && requestIterator.hasNext()) {
                            JsonRpcResponse jsonRpcResponse = responseIterator.next();
                            BridgeServiceRequest request = requestIterator.next();
                            if (jsonRpcResponse.getError() != null)
                                queueRequest(request);
                            else
                                updateMetersOnSuccess(request);
                        }
                    }
                });
            }
        } catch (Exception e) {
            logger.error(LogMessages.BEACONSERVERTRACK02.getMessage(e.getMessage()));
        }
    }

    private void queueRequest(BridgeServiceRequest request) {
        if (!eventQueue.put(request)) {
            updateMetersOnFailure(request);
            logger.error(LogMessages.BEACONSERVERTRACK03.getMessage(request.toString()));
        }
    }

    public void stopQueueProcessor() {
        this.isShutdown = true;
        List<BridgeServiceRequest> requests = new ArrayList<>();
        for (int c = 0; c < 2000; c++) {
            eventQueue.pollMultiple(requests);
            if (requests.isEmpty()) {
                break;
            } else {
                CompletableFuture<KingHttpResponse> futureResponse = trackingUtil.sendRequest(requests);
            }
            requests.clear();
        }
        if (!this.eventQueue.isEmpty())
            logger.error("System is shutting down. {} items in the Event Queue will not be logged.", this.eventQueue.getSize());
    }

    public void sendBridgeRequest(BridgeServiceRequest request) {
        queueRequest(request);
    }

    private void updateMetersOnSuccess(BridgeServiceRequest request) {
        eventLogSuccessCnt.incr();
    }

    private void updateMetersOnFailure(BridgeServiceRequest request) {
        eventLogFailureCnt.incr();
    }
}
