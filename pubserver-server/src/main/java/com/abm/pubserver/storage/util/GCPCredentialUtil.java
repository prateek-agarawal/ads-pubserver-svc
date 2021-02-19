package com.abm.pubserver.storage.util;

import com.google.common.base.Strings;
import com.king.pflight.core.resources.ClassPathResourceResolver;
import com.king.pflight.core.resources.FileSystemResourceResolver;
import com.king.pflight.core.resources.Resource;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GCPCredentialUtil {

    public static String loadFromStatic(String filename) throws Exception {
        if (Strings.isNullOrEmpty(filename))
            throw new Exception("No file name provided for loading credential");

        Resource resource = FileSystemResourceResolver.load(filename);
        if (resource == null) {
            resource = ClassPathResourceResolver.load(filename);
            if (resource == null) {
                throw new Exception("Failed to load resource " + filename + " from both the filesystem and classpath.");
            }
        }
        String credential = resource.readAsString();
        log.info("GCP credential loaded from {}", filename);
        return credential;
    }
}
