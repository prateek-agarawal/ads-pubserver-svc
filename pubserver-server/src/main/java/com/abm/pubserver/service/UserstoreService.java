package com.abm.pubserver.service;

import com.abm.mediation.view.AppSetupResult;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.config.UserStoreConfig;
import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.exception.UserstoreUpdateException;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.model.UserstoreEvent;
import com.abm.pubserver.util.UserIdEncryptionUtil;
import com.abm.userstore.client.BuilderUtil;
import com.abm.userstore.client.UpdateResponse;
import com.abm.userstore.client.UserStoreUpdateApi;
import com.abm.userstore.client.util.NRTAttributeBuilder;
import com.abm.userstore.types.v1.NRTAttributes;
import com.google.inject.Inject;
import com.google.protobuf.InvalidProtocolBufferException;
import com.king.pflight.config.StaticConfig;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.CompletableFuture;

import static org.apache.commons.lang3.StringUtils.isBlank;

/**
 * Service to handle updating NRT attributes in userstore.
 */
@Slf4j
public class UserstoreService {
    public static final String AD_PLAY_TIMESTAMP = "adPlayTimestamp";

    public static final String NRT_ATTRIBUTE_BUILD_FAILURE = "nrt_attribute_build_failure";

    public static final String GAM_MACRO_STRING_START = "%";
    private final AppSetupCache appSetupCache;
    private final CacheableMetrics metrics;
    public static final String USERSTORE = "userstore";
    private final UserStoreUpdateApi updateClient;

    @Inject
    public UserstoreService(StaticConfig staticConfig, AppSetupCache appSetupCache, CacheableMetrics metrics) {
        this.appSetupCache = appSetupCache;
        this.metrics = metrics;

        UserStoreConfig userStoreConfig = staticConfig.get(USERSTORE, UserStoreConfig.class);
        try {
            this.updateClient = BuilderUtil.getNRTBuilder()
                    .withAddress(userStoreConfig.getUrl())
                    .withEncryption(Boolean.parseBoolean(userStoreConfig.getIsTls()))
                    .withLoadBalancing(Boolean.parseBoolean(userStoreConfig.getIsLoadBalancing()))
                    .withTimeout(userStoreConfig.getTimeoutMillis())
                    .build();
        } catch (Exception e) {
            throw new UserstoreUpdateException("Unable to build client on address " + userStoreConfig.getUrl(), e);
        }
    }

    /**
     * @param userstoreEvent Processes the incoming request.
     * Custom NRT attribute adPlayTimestamp is updated for passed coreuserid and api-key.
     */
    public void processRequest(UserstoreEvent userstoreEvent) {

        try {
            validateEvent(userstoreEvent);
        } catch (Exception e) {
            this.metrics.userstoreNRTInvalidRequestCount().incr();
            log.error(String.format("Invalid Event %s", e.getMessage()));
            return;
        }

        AppSetupResult appSetupResult = this.appSetupCache.get(userstoreEvent.getApiKey());
        int appId = appSetupResult.getKingAppId();
        String decryptedUserId = String.valueOf(UserIdEncryptionUtil.decrypt(userstoreEvent.getCoreUserId()));
        NRTAttributes attr;
        long adImpressionTimestamp = (isBlank(userstoreEvent.getTimestamp())
                || userstoreEvent.getTimestamp().startsWith(GAM_MACRO_STRING_START))
                ? System.currentTimeMillis() : Long.parseLong(userstoreEvent.getTimestamp());

        debugLogging(LogMessages.USESTOREUPDATE_REQUEST.getMessage(decryptedUserId, appId, userstoreEvent.getCreativeId(),
                userstoreEvent.getAdUnitId(),
                userstoreEvent.getLineItemId(),
                userstoreEvent.getEvent(),
                adImpressionTimestamp));

        this.metrics.userstoreNRTRequestEventCountByAppId(appId).incr();

        try {
            attr = NRTAttributeBuilder.newInstance().setCustomField(AD_PLAY_TIMESTAMP, adImpressionTimestamp).build();
        } catch (InvalidProtocolBufferException e) {
            this.metrics.userStoreNRTUpdateFailureCount(NRT_ATTRIBUTE_BUILD_FAILURE, appId);
            throw new UserstoreUpdateException(String.format(LogMessages.USERSTOREUPDATE_NRTBUILD_FAILURE.getMessage(decryptedUserId, appId)), e);
        }

        CompletableFuture<UpdateResponse> future = this.updateClient.updateState(appId, decryptedUserId, attr);

        try {
            future.get();
        } catch (Exception e) {
            log.error(String.format(LogMessages.USERSTOREUPDATE_NRTUPDATE_FAILURE.getMessage(userstoreEvent.getCoreUserId(), appId)));
            if (e instanceof StatusRuntimeException) {
                this.metrics.userStoreNRTUpdateFailureCount(((StatusRuntimeException) e).getStatus().getCode().name(), appId).incr();
            } else {
                this.metrics.userStoreNRTUpdateFailureCount(Status.UNKNOWN.getCode().name(), appId);
            }
        }
    }

    private void debugLogging(String message) {
        if (log.isDebugEnabled()) {
            log.debug(message);
        }
    }

    /**
     * @param userstoreEvent received userstore event.
     * @throws UserstoreUpdateException
     * Checks if coreuserid and api-key is provided and valid.
     * Throws an exception if no value is provided or GAM Macro substitution doesn't work.
     */
    private void validateEvent(UserstoreEvent userstoreEvent) throws UserstoreUpdateException {
        String coreUserId = userstoreEvent.getCoreUserId();
        String apiKey = userstoreEvent.getApiKey();
        if (isBlank(coreUserId) || coreUserId.startsWith(GAM_MACRO_STRING_START)) {
            throw new UserstoreUpdateException(String.format("Invalid coreuserid: %s", coreUserId));
        }
        if (isBlank(apiKey) || apiKey.startsWith(GAM_MACRO_STRING_START)) {
            throw new UserstoreUpdateException(String.format("Invalid apikey: %s", apiKey));
        }
    }
}
