package com.abm.pubserver.downloader;

import com.abm.pubserver.config.GCSConfig;
import com.abm.pubserver.storage.GCSManager;
import com.abm.pubserver.storage.GCSManagerImpl;
import com.abm.pubserver.model.BeaconConfigView;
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

import static com.abm.pubserver.constants.Constants.CURRENT_BEACON_CONFIG_DIR;
import static com.abm.pubserver.constants.Constants.GCS_BEACON_PATH_PREFIX;

@Slf4j
public class BeaconConfigDownloaderImpl implements BeaconConfigDownloader{

    private static final ObjectMapper MAPPER= ObjectMapperUtil.getObjectMapper();

    private GCSManager gcsManager;

    private String bucketName;

    private String pathPrefix;

    private AtomicLong currentBeaconConfigFileCreated = new AtomicLong(0);

    @Inject
    public BeaconConfigDownloaderImpl(StaticConfig config, @Named("GCSPathIdentifier") String pathIdentifier) throws Exception {
        GCSConfig sspGcsConfig = config.get("gcs.pubserver", GCSConfig.class);
        this.gcsManager = new GCSManagerImpl(sspGcsConfig);
        this.bucketName = sspGcsConfig.getBucket();
        this.pathPrefix = GCS_BEACON_PATH_PREFIX + pathIdentifier + "/";
    }

    @Override
    public Optional<BeaconConfigView> getLatestBeaconConfigView() {
        Blob nextBeaconConfigViewBlob = getLatestView(currentBeaconConfigFileCreated, pathPrefix + CURRENT_BEACON_CONFIG_DIR);
        if (nextBeaconConfigViewBlob == null)
            return Optional.empty();

        return getBeaconConfigView(nextBeaconConfigViewBlob);
    }

    private Optional<BeaconConfigView> getBeaconConfigView(Blob beaconConfigViewBlob) {
        return Optional.ofNullable(beaconConfigViewBlob.getContent())
                .map(content -> {
                    BeaconConfigView beaconConfigView = null;
                    try {
                        beaconConfigView = MAPPER.readValue(content, BeaconConfigView.class);
                    } catch (IOException e) {
                        log.error("Failed to deserialize beaconconfig with name [{}]: \n", beaconConfigViewBlob.getName(), e);
                    }
                    return beaconConfigView;
                });
    }

    @Override
    public Optional<BeaconConfigView> adminRefreshBeaconConfigView() {
        return Optional.empty();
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
