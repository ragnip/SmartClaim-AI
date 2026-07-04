package com.smartclaim.document.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/** Creates the configured bucket on startup if it doesn't exist yet - keeps local/dev setup to a single `docker compose up`. */
@Component
public class S3BucketInitializer {

    private static final Logger log = LoggerFactory.getLogger(S3BucketInitializer.class);

    private final S3Client s3Client;
    private final StorageProperties properties;

    public S3BucketInitializer(S3Client s3Client, StorageProperties properties) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @PostConstruct
    public void ensureBucketExists() {
        try {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(properties.getBucket()).build());
            log.info("Created S3 bucket {}", properties.getBucket());
        } catch (BucketAlreadyOwnedByYouException ex) {
            log.debug("S3 bucket {} already exists", properties.getBucket());
        }
    }
}
