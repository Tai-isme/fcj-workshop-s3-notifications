package com.workshop.excel.config;

import software.amazon.awssdk.regions.Region;

public class AwsClientConfig {
    public static Region getRegion() {
        String region = System.getenv("AWS_REGION");
        return Region.of(region != null ? region : "ap-southeast-1");
    }
}