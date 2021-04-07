package com.abm.pubserver.downloader;

import com.abm.mediation.view.NetworkView;
import com.abm.pubserver.config.GCSConfig;
import com.abm.mediation.view.AppSetupView;
import com.abm.pubserver.storage.GCSManager;
import com.abm.pubserver.storage.GCSManagerImpl;
import com.abm.pubserver.util.ObjectMapperUtil;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.google.api.gax.paging.Page;
import com.google.cloud.storage.Blob;
import com.google.inject.name.Named;
import com.king.pflight.core.config.StaticConfig;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static com.abm.pubserver.constants.Constants.CURRENT_APP_SETUP_VIEW_DIR;
import static com.abm.pubserver.constants.Constants.CURRENT_NETWORK_DIR;
import static com.abm.pubserver.constants.Constants.GCS_MEDIATION_PATH_PREFIX;


@Slf4j
public class MediationConfigDownloaderImpl implements MediationConfigDownloader {

    private static final ObjectMapper MAPPER= ObjectMapperUtil.getObjectMapper();

    private GCSManager gcsManager;

    private String bucketName;

    private String pathPrefix;

    private AtomicLong currentAppSetupFileCreated = new AtomicLong(0);
    private AtomicLong currentNetworkFileCreated = new AtomicLong(0);

    @Inject
    public MediationConfigDownloaderImpl(StaticConfig config, @Named("GCSPathIdentifier") String pathIdentifier) throws Exception {
        GCSConfig sspGcsConfig = config.get("gcs.pubserver", GCSConfig.class);
        this.gcsManager = new GCSManagerImpl(sspGcsConfig);
        this.bucketName = sspGcsConfig.getBucket();
        this.pathPrefix = GCS_MEDIATION_PATH_PREFIX + pathIdentifier + "/";
    }

    @Override
    public Optional<AppSetupView> getLatestAppSetupView() {
        Blob nextAppSetupBlob = getLatestView(currentAppSetupFileCreated, pathPrefix + CURRENT_APP_SETUP_VIEW_DIR);
        if (nextAppSetupBlob == null) {
            return Optional.empty();
        }
        return getLatestAppSetupView(nextAppSetupBlob);
    }

    @Override
    public Optional<AppSetupView> adminRefreshAppSetupView() {
        return Optional.empty();
    }

    private Optional<AppSetupView> getLatestAppSetupView(Blob nextAppSetupBlob) {
        return Optional.ofNullable(nextAppSetupBlob.getContent())
                .map(content -> {
                    AppSetupView appSetupView = null;
                    try {
                        appSetupView = MAPPER.readValue(content, AppSetupView.class);
                    } catch (IOException e) {
                        log.error("Failed to deserialize appSetupView with name [{}]: \n", nextAppSetupBlob.getName(), e);
                    }
                    return appSetupView;
                });
    }

    @Override
    public Optional<NetworkView> getLatestNetworkView() {
        Blob nextNetworkViewBlob = getLatestView(currentNetworkFileCreated, pathPrefix + CURRENT_NETWORK_DIR);
        if (nextNetworkViewBlob == null)
            return Optional.empty();

        return getNetworkView(nextNetworkViewBlob);
    }

    private Optional<NetworkView> getNetworkView(Blob networkViewBlob) {
        return Optional.ofNullable(networkViewBlob.getContent())
                .map(content -> {
                    NetworkView networkView = null;
                    try {
                        networkView = MAPPER.readValue(content, NetworkView.class);
                    } catch (IOException e) {
                        log.error("Failed to deserialize networkView with name [{}]: \n", networkViewBlob.getName(), e);
                    }
                    return networkView;
                });
    }

    @Override
    public Optional<NetworkView> adminRefreshNetworkView() {
        currentNetworkFileCreated = new AtomicLong(0);
        return getLatestNetworkView();
    }

    private Blob getLatestView(AtomicLong currentCreated, String dirPath) {
        Page<Blob> viewBlobs = gcsManager.getObjectsByPrefix(bucketName, dirPath);

        Blob nextViewToAdd = null;
        for (Blob viewBlob : viewBlobs.iterateAll()) {
            long nextCreated = viewBlob.getCreateTime();
            if (nextCreated > currentCreated.get()) {
                nextViewToAdd = viewBlob;
                currentCreated.set(nextCreated);
            }
        }
        return nextViewToAdd;
    }
}
