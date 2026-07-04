package com.smartclaim.document.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from smartclaim.storage.* - see config-repo/document-service.yml. Same code path works against real AWS S3 or local MinIO. */
@ConfigurationProperties(prefix = "smartclaim.storage")
public class StorageProperties {

    private String endpoint;
    private String bucket;
    private String accessKey;
    private String secretKey;
    private String region;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }
}
