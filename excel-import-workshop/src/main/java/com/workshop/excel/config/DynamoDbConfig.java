package com.workshop.excel.config;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class DynamoDbConfig {
    private static DynamoDbClient instance;
    
    public static DynamoDbClient getInstance() {
        if (instance == null) {
            instance = DynamoDbClient.builder()
                .region(AwsClientConfig.getRegion())
                .build();
        }
        return instance;
    }
}