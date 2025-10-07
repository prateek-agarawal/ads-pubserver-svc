package com.abm.pubserver.net;

import com.king.metrics.metering.MeterApiResolver;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.executor.ExecutorManager;
import com.king.platform.net.http.HttpClient;

import com.google.inject.Inject;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

public class KingHttpClientAsyncHttpFetcherProvider implements AsyncHttpFetcherProvider {

    // pool of httpconfig
    private final Map<String, KingHttpClientAsyncHttpFetcher> fetchers = new ConcurrentHashMap<>();
    private final ExecutorManager executorManager;
    private final HttpClient httpClient;
    private final Executor sharedExecutor;
    private final MeterApiResolver meterApiResolver;
    private final CoreHttpConfig coreHttpConfig;
    private final StaticConfig staticConfig;

    @Inject
    public KingHttpClientAsyncHttpFetcherProvider(MeterApiResolver meterApiResolver, ExecutorManager executorManager, HttpClient httpClient, StaticConfig config) {
        this.staticConfig = config;
        this.coreHttpConfig = Objects.requireNonNullElse(config.get("core.http.all", CoreHttpConfig.class), new CoreHttpConfig());
        this.meterApiResolver = meterApiResolver;
        this.executorManager = executorManager;
        this.sharedExecutor = executorManager.createTaskExecutor("http-client")
                .poolSize(coreHttpConfig.getCallbackExecutorThreads() == null ? 25 : coreHttpConfig.getCallbackExecutorThreads())
                .maxPoolSize(coreHttpConfig.getCallbackExecutorThreads() == null ? 25 : coreHttpConfig.getCallbackExecutorThreads())
                .rejectedExecutionHandler(new ABMRejectedExecutionHandler(meterApiResolver.meterApi(ABMExecutorMeters.class), "http-client"))
                .taskQueueSize(coreHttpConfig.getTaskExecutorQueueSize() == null ? 100 : coreHttpConfig.getTaskExecutorQueueSize())
                .build();
        this.httpClient = httpClient;
    }

    public synchronized AsyncHttpFetcher get(HttpConfig config) {
        return this.get(config, config.name());
    }

    private synchronized AsyncHttpFetcher get(HttpConfig config, String name) {
        if (this.fetchers.containsKey(name)) {
            return this.fetchers.get(name);
        } else {
            DelegatingHttpConfig delegatingHttpConfig = new DelegatingHttpConfig(config, name, staticConfig);
            KingHttpClientAsyncHttpFetcher httpFetcher = this.create(delegatingHttpConfig, name);
            this.fetchers.put(name, httpFetcher);
            return httpFetcher;
        }
    }

    private KingHttpClientAsyncHttpFetcher create(HttpConfig httpConfig, String name) {
        AsyncHttpFetcherMeters asyncHttpFetcherMeters = new AsyncHttpFetcherMeters(this.meterApiResolver, name);
        Executor executor = this.sharedExecutor;
        if (httpConfig.getExecutorType() == HttpConfig.ExecutorType.Dedicated) {
            executor = this.executorManager.createTaskExecutor("http-client-" + httpConfig.name())
                    .poolSize(httpConfig.getExecutorFixedThreadPoolSize())
                    .maxPoolSize(httpConfig.getExecutorFixedThreadPoolSize())
                    .rejectedExecutionHandler(new ABMRejectedExecutionHandler(meterApiResolver.meterApi(ABMExecutorMeters.class), "http-client-" + httpConfig.name()))
                    .taskQueueSize(httpConfig.getTaskExecutorQueueSize() == 0 ? 100 : httpConfig.getTaskExecutorQueueSize())
                    .build();
        }

        HttpConfig.LatchType latchType = httpConfig.getMaxParallelLatchType();
        Latch latch;
        switch (latchType) {
            case Evicting:
                latch = new EvictingLatch(httpConfig.getMaxParallelRequests());
                break;
            case Blocking:
                latch = new BlockingLatch(httpConfig.getMaxParallelRequests());
                break;
            default:
                throw new IllegalArgumentException("latchType needs to be set to either counting or blocking in httpConfiguration for " + name);
        }

        int maxIdleTime = httpConfig.getMaxIdleTime();
        int maxRequestTime = httpConfig.getMaxRequestTime();
        int maxPendingRequests = httpConfig.getMaxPendingRequests();
        return new KingHttpClientAsyncHttpFetcher(this.httpClient, asyncHttpFetcherMeters, executor, maxIdleTime, maxRequestTime, maxPendingRequests, latch, this.executorManager);
    }
}
