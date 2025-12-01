package com.workshop.excel.config;

import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

public class CognitoConfig {
  private static CognitoIdentityProviderClient instance;

  private CognitoConfig() {}

  public static synchronized CognitoIdentityProviderClient getInstance() {
    if (instance == null) {
      instance =
          CognitoIdentityProviderClient.builder().region(AwsClientConfig.getRegion()).build();
    }
    return instance;
  }

  public static String getUserPoolClientId() {
    return System.getenv("USER_POOL_CLIENT_ID");
  }
}
