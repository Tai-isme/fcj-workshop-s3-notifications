package com.workshop.excel.config;

import software.amazon.awssdk.services.s3.S3Client;

public class S3Config {
    private static S3Client instance;

    public static synchronized S3Client getInstance() {
        if (instance == null) {
            instance = S3Client.builder()
                    .region(AwsClientConfig.getRegion())
                    .build();
        }
        return instance;
    }
}
