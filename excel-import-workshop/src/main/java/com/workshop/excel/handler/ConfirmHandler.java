package com.workshop.excel.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.workshop.excel.config.CognitoConfig;
import com.workshop.excel.util.ApiResponse;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CognitoIdentityProviderException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ConfirmSignUpRequest;

@Slf4j
public class ConfirmHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
  private final CognitoIdentityProviderClient cognitoClient;
  private final String clientId;

  public ConfirmHandler() {
    this.cognitoClient = CognitoConfig.getInstance();
    this.clientId = CognitoConfig.getUserPoolClientId();
  }

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Processing user confirmation");

    try {
      @SuppressWarnings("unchecked")
      Map<String, String> body = ApiResponse.parseBody(input.getBody(), Map.class);

      String email = body.get("email");
      String confirmationCode = body.get("confirmation_code");

      if (email == null || email.isEmpty()) {
        return ApiResponse.badRequest("email is required");
      }
      if (confirmationCode == null || confirmationCode.isEmpty()) {
        return ApiResponse.badRequest("confirmation_code is required");
      }

      log.info("Confirming user: {}", email);

      ConfirmSignUpRequest confirmRequest =
          ConfirmSignUpRequest.builder()
              .clientId(clientId)
              .username(email)
              .confirmationCode(confirmationCode)
              .build();

      cognitoClient.confirmSignUp(confirmRequest);

      Map<String, Object> response = new HashMap<>();
      response.put("message", "User confirmed successfully. You can now login.");

      return ApiResponse.success(response);

    } catch (CognitoIdentityProviderException e) {
      log.error("Cognito error during confirmation: {}", e.awsErrorDetails().errorMessage(), e);
      return ApiResponse.badRequest(e.awsErrorDetails().errorMessage());
    } catch (Exception e) {
      log.error("Error during confirmation", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
