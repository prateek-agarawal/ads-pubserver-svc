package com.abm.pubserver.net;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalListener;
import com.google.common.cache.RemovalNotification;
import com.king.pflight.core.executor.ExecutorManager;
import com.king.platform.net.http.BuiltClientRequest;
import com.king.platform.net.http.BuiltClientRequestWithBody;
import com.king.platform.net.http.ByteArrayResponseBodyConsumer;
import com.king.platform.net.http.HttpCallback;
import com.king.platform.net.http.HttpClient;
import com.king.platform.net.http.HttpClientRequestBuilder;
import com.king.platform.net.http.HttpClientRequestWithBodyBuilder;
import com.king.platform.net.http.HttpResponse;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * (TODO) Future enhancements:
 * - Make this more in the style of fluent builders that the king-http-client has.
 * - Get rid of callbacks, only use CompletableFutures
 */
@Slf4j
public class KingHttpClientAsyncHttpFetcher implements AsyncHttpFetcher {
    private final HttpClient httpClient;
    private final AsyncHttpFetcherMeters asyncHttpFetcherMeters;
    private final Executor executor;
    private final int idleTimeoutMillis;
    private final int maxRequestTimeMillis;
    private final Latch maxParallelRequestLatch;
    private final LinkedBlockingDeque<HttpCall> pendingRequestsQueue;
    private static AtomicInteger taskId = new AtomicInteger();
    private final Cache<String, String> callsCache;

    public KingHttpClientAsyncHttpFetcher(HttpClient httpClient, AsyncHttpFetcherMeters asyncHttpFetcherMeters, Executor executor, int idleTimeoutMillis, int maxRequestTimeMillis, int maxPendingRequests, Latch maxParallelRequestLatch, ExecutorManager executorManager) {
        this.httpClient = httpClient;
        this.asyncHttpFetcherMeters = asyncHttpFetcherMeters;
        this.executor = executor;
        this.idleTimeoutMillis = idleTimeoutMillis;
        this.maxRequestTimeMillis = maxRequestTimeMillis;
        this.maxParallelRequestLatch = maxParallelRequestLatch;
        this.pendingRequestsQueue = new LinkedBlockingDeque<>(maxPendingRequests);

        CacheBuilder cacheBuilder = CacheBuilder.newBuilder();

        cacheBuilder.expireAfterWrite(maxRequestTimeMillis * 5, TimeUnit.MILLISECONDS);

        cacheBuilder.removalListener(new RemovalListener<String, String>() {
            @Override
            public void onRemoval(RemovalNotification<String, String> notification) {
                if (notification.wasEvicted()) {
                    log.error("Waited five times of max request time, releasing latch, for requestId: {}, url: {}",
                            notification.getKey(), notification.getValue());
                    asyncHttpFetcherMeters.decActive();
                    maxParallelRequestLatch.release();
                }
            }
        });
        callsCache = cacheBuilder.build();

        // This will execute the http calls when a latch is available
        executorManager.createTaskExecutor("asyncfetcher-longrunning-" + taskId.getAndIncrement()).build().submit(this::executeHttpCalls);
    }

    private void executeHttpCalls() {
        while(true) {
            try {

                HttpCall httpCall = KingHttpClientAsyncHttpFetcher.this.pendingRequestsQueue.pollFirst(1L, TimeUnit.SECONDS);
                if (httpCall != null) {
                    asyncHttpFetcherMeters.removedFromQueue();
                    if (!maxParallelRequestLatch.acquire()) {
                        asyncHttpFetcherMeters.incFailed(AsyncHttpFetcherMeters.FailedReason.MAX_PARALLEL);
                        httpCall.initialException(new IllegalStateException("Max parallel requests has been reached!"));
                    } else {
                        callsCache.put(httpCall.getRequestId(), httpCall.getUrl());
                        httpCall.execute();
                    }
                }

            } catch (Exception var2) {
                // TODO
            }
        }
    }

    public CompletableFuture<KingHttpResponse> get(final URI url) {
        return this.doGet(null, url, null);
    }

    public CompletableFuture<KingHttpResponse> get(URI url, Map<CharSequence, CharSequence> headers) {
        return this.doGet(null, url, headers);
    }

    public void get(KingFutureCallback<KingHttpResponse> callback, URI url) {
        this.doGet(callback, url, null);
    }

    public void get(KingFutureCallback<KingHttpResponse> callback, URI url, Map<CharSequence, CharSequence> headers) {
        this.doGet(callback, url, headers);
    }

    public CompletableFuture<KingHttpResponse> post(URI url, byte[] postBody) {
        return this.doPost(null, url, null, postBody, null);
    }

    // We only use this one
    public CompletableFuture<KingHttpResponse> post(URI url, byte[] postBody, Map<CharSequence, CharSequence> headers) {
        return this.doPost(null, url, null, postBody, headers);
    }

    private CompletableFuture<KingHttpResponse> doPost(KingFutureCallback<KingHttpResponse> callback, URI url, Map<String, String> parameters, byte[] postBody, Map<CharSequence, CharSequence> headers) {
        CompletableFuture<KingHttpResponse> completableFuture = new CompletableFuture<>();
        HttpClientRequestWithBodyBuilder builder = this.httpClient.createPost(url.toString()).keepAlive(true).idleTimeoutMillis(this.idleTimeoutMillis).totalRequestTimeoutMillis(this.maxRequestTimeMillis).executingOn(this.executor);
        if (headers != null) {
            builder.addHeaders(headers);
        }

        if (postBody != null) {
            builder.content(postBody);
        }

        if (parameters != null) {
            builder.addFormParameters(parameters);
        }

        BuiltClientRequestWithBody<byte[]> builtClientRequest = builder.build(ByteArrayResponseBodyConsumer::new);
        HttpCallWithBody httpCallWithBody = new HttpCallWithBody(completableFuture, builtClientRequest, url, callback);
        if (this.pendingRequestsQueue.offer(httpCallWithBody)) {
            this.asyncHttpFetcherMeters.addedToQueue();
        } else {
            httpCallWithBody.initialException(new Exception("Failed to add http job to queue, Max pending request has been reached"));
            this.asyncHttpFetcherMeters.incFailed(AsyncHttpFetcherMeters.FailedReason.MAX_PENDING);
        }

        return completableFuture;
    }

    private CompletableFuture<KingHttpResponse> doGet(KingFutureCallback<KingHttpResponse> callback, URI url, Map<CharSequence, CharSequence> headers) {
        CompletableFuture<KingHttpResponse> completableFuture = new CompletableFuture<>();
        HttpClientRequestBuilder builder = this.httpClient.createGet(url.toString()).keepAlive(true).idleTimeoutMillis(this.idleTimeoutMillis).totalRequestTimeoutMillis(this.maxRequestTimeMillis).executingOn(this.executor);
        if (headers != null) {
            builder.addHeaders(headers);
        }

        BuiltClientRequest<byte[]> builtClientRequest = builder.build(ByteArrayResponseBodyConsumer::new);
        HttpCallWithoutBody httpCall = new HttpCallWithoutBody(completableFuture, builtClientRequest, url, callback);
        if (this.pendingRequestsQueue.offer(httpCall)) {
            this.asyncHttpFetcherMeters.addedToQueue();
        } else {
            httpCall.initialException(new Exception("Failed to add http job to queue, Max pending request has been reached"));
            this.asyncHttpFetcherMeters.incFailed(AsyncHttpFetcherMeters.FailedReason.MAX_PENDING);
        }

        return completableFuture;
    }

    private class CallbackWrapper implements HttpCallback<byte[]> {
        private final URI url;
        private final KingFutureCallback<KingHttpResponse> callback;
        private final CompletableFuture<KingHttpResponse> completableFuture;
        private long startTime;
        private final String requestId;

        private CallbackWrapper(URI url, KingFutureCallback<KingHttpResponse> callback, CompletableFuture<KingHttpResponse> completableFuture, String requestId) {
            this.url = url;
            this.callback = callback;
            this.completableFuture = completableFuture;
            this.requestId = requestId;
        }

        public void starting() {
            this.startTime = System.currentTimeMillis();
            KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.incActive();
        }

        public void onCompleted(HttpResponse<byte[]> httpResponse) {
            if (log.isTraceEnabled()) {
                log.trace("Completed http against " + this.url + ", Http status: " + httpResponse.getStatusCode() + " body: " + new String(httpResponse.getBody()));
            }

            KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.incSuccess();
            if (KingHttpClientAsyncHttpFetcher.this.callsCache.getIfPresent(requestId) != null) {
                KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.decActive();
                KingHttpClientAsyncHttpFetcher.this.maxParallelRequestLatch.release();
                KingHttpClientAsyncHttpFetcher.this.callsCache.invalidate(requestId);
            }
            KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.measureResponseTime(System.currentTimeMillis() - this.startTime);
            KingHttpResponseAdapter kingHttpResponseAdapter = new KingHttpResponseAdapter(httpResponse);
            if (this.callback != null) {
                try {
                    this.callback.onSuccess(kingHttpResponseAdapter);
                } finally {
                    // TODO
                }
            }

            this.completableFuture.complete(kingHttpResponseAdapter);
        }

        public void onError(Throwable throwable) {
            log.error("Failed to call " + this.url, throwable);
            KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.incFailed(AsyncHttpFetcherMeters.FailedReason.HTTP_EXCEPTION);
            if (KingHttpClientAsyncHttpFetcher.this.callsCache.getIfPresent(requestId) != null) {
                KingHttpClientAsyncHttpFetcher.this.asyncHttpFetcherMeters.decActive();
                KingHttpClientAsyncHttpFetcher.this.maxParallelRequestLatch.release();
                KingHttpClientAsyncHttpFetcher.this.callsCache.invalidate(requestId);
            }
            this.triggerException(throwable);
        }

        private void triggerException(Throwable throwable) {
            Exception exception = new Exception(throwable);
            if (this.callback != null) {
                try {
                    this.callback.onError(exception);
                } finally {
                    // TODO
                }
            }

            this.completableFuture.completeExceptionally(exception);
        }
    }

    private class HttpCallWithBody implements HttpCall {
        private final CallbackWrapper callbackWrapper;
        private final BuiltClientRequestWithBody<byte[]> builtClientRequest;
        private final String requestId;
        private final String url;

        private HttpCallWithBody(CompletableFuture<KingHttpResponse> completableFuture, BuiltClientRequestWithBody<byte[]> builtClientRequest, URI url, KingFutureCallback<KingHttpResponse> callback) {
            this.builtClientRequest = builtClientRequest;
            this.requestId = UUID.randomUUID().toString();
            this.url = url.toString();

            log.debug("New HttpCall with body with requestId: {}, for url: {}", requestId, url.toString());

            this.callbackWrapper = KingHttpClientAsyncHttpFetcher.this.new CallbackWrapper(url, callback, completableFuture, requestId);
            builtClientRequest.withHttpCallback(this.callbackWrapper);
        }

        public void execute() {
            this.callbackWrapper.starting();
            this.builtClientRequest.execute();
        }

        public void initialException(Exception initialException) {
            this.callbackWrapper.triggerException(initialException);
        }

        public String getRequestId() {
            return requestId;
        }

        public String getUrl() {
            return url;
        }

    }

    private class HttpCallWithoutBody implements HttpCall {
        private final CallbackWrapper callbackWrapper;
        private final BuiltClientRequest<byte[]> builtClientRequest;
        private final String requestId;
        private final String url;


        private HttpCallWithoutBody(CompletableFuture<KingHttpResponse> completableFuture, BuiltClientRequest<byte[]> builtClientRequest, URI url, KingFutureCallback<KingHttpResponse> callback) {
            this.builtClientRequest = builtClientRequest;
            this.requestId = UUID.randomUUID().toString();
            this.url = url.toString();
            log.debug("New HttpCall without body with requestId: {}, for url: {}", requestId, url.toString());
            this.callbackWrapper = KingHttpClientAsyncHttpFetcher.this.new CallbackWrapper(url, callback, completableFuture, requestId);
            builtClientRequest.withHttpCallback(this.callbackWrapper);
        }

        public void execute() {
            this.callbackWrapper.starting();
            this.builtClientRequest.execute();
        }

        public void initialException(Exception initialException) {
            this.callbackWrapper.triggerException(initialException);
        }

        public String getRequestId() {
            return requestId;
        }

        public String getUrl() {
            return url;
        }
    }

    private interface HttpCall {
        void execute();

        void initialException(Exception initialException);

        String getRequestId();

        String getUrl();
    }
}

