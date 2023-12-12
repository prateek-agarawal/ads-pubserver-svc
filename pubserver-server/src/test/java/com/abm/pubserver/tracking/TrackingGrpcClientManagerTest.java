package com.abm.pubserver.tracking;

import com.abm.pubserver.config.GrpcTrackingConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.tracking.client.EventTrackingClient;
import com.abm.tracking.client.EventTrackingResponse;
import com.king.constants.EventParameters;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;
import com.king.pflight.config.StaticConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.when;


public class TrackingGrpcClientManagerTest {

    private TrackingGrpcClientManager trackingGrpcClientManager;
    private CacheableMetrics cacheableMetrics;
    private EventTrackingClient client;
    private StaticConfig staticConfig;
    private GrpcTrackingConfig grpcTrackingConfig;

    @BeforeEach
    public void setUp() {
        cacheableMetrics = mockMetrics();
        client = mock(EventTrackingClient.class);
        staticConfig = mock(StaticConfig.class);
        grpcTrackingConfig = mock(GrpcTrackingConfig.class);
        when(staticConfig.get("tracking.grpc", GrpcTrackingConfig.class)).thenReturn(grpcTrackingConfig);
        when(grpcTrackingConfig.getAddress()).thenReturn("mediation-qa.cloud.abminfra.net:443");
        trackingGrpcClientManager = new TrackingGrpcClientManager(cacheableMetrics, staticConfig);
    }

   // @Test
    public void testSendEvent() {

        EventParameters eventParameters = mock(EventParameters.class);
        EventTrackingResponse eventTrackingResponse = new EventTrackingResponse() {
            @Override
            public Long[] getSequences() {
                return new Long[10];
            }

            @Override
            public int size() {
                return 10;
            }
        };
        when(client.appTrack(anyInt(), anyString(), anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(eventTrackingResponse));
        trackingGrpcClientManager.sendEvent(1, eventParameters, 1, "1", "xyz", "no", 12333L, "live", "10")
                .thenAccept(eventTrackingResponse2 -> {
                    assertEquals(10, eventTrackingResponse2.size());
                    assertEquals(10, eventTrackingResponse2.getSequences());
                });
    }

    //@Test
    public void testSendEvent_Exception() {

        EventParameters eventParameters = mock(EventParameters.class);
        EventTrackingResponse eventTrackingResponse = new EventTrackingResponse() {
            @Override
            public Long[] getSequences() {
                return new Long[10];
            }

            @Override
            public int size() {
                return 10;
            }
        };
        when(client.appTrack(anyInt(), anyString(), anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(eventTrackingResponse));
        trackingGrpcClientManager.sendEvent(1, eventParameters, 1, "1", "xyz", "no", 12333L, "live", null)
                .thenAccept(eventTrackingResponse2 -> {
                    assertEquals(10, eventTrackingResponse2.size());
                    assertEquals(10, eventTrackingResponse2.getSequences());
                });
    }

    public static CacheableMetrics mockMetrics() {
        return mock(CacheableMetrics.class, invocation -> {
            if (Counter.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Counter.class);
            } else if (Sampler.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Sampler.class);
            } else if (Value.class.equals(invocation.getMethod().getReturnType())) {
                return mock(Value.class);
            } else {
                throw new IllegalArgumentException("Return type " + invocation.getMethod().getReturnType() + " is not supported for mocked metrics");
            }
        });
    }
}
