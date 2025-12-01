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
import software.amazon.awssdk.services.cognitoidentityprovider.model.GlobalSignOutRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.GlobalSignOutResponse;

@Slf4j
public class LogoutHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
  private final CognitoIdentityProviderClient cognitoClient;

  public LogoutHandler() {
    this.cognitoClient = CognitoConfig.getInstance();
  }

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Processing user logout");

    try {
      // Get access token from Authorization header
      Map<String, String> headers = input.getHeaders();
      String authHeader = headers != null ? headers.get("Authorization") : null;
      
      if (authHeader == null || authHeader.isEmpty()) {
        return ApiResponse.unauthorized("Authorization header is required");
      }

      // Extract token (format: "Bearer <token>")
      String accessToken = authHeader;
      if (authHeader.startsWith("Bearer ")) {
        accessToken = authHeader.substring(7);
      }

      log.info("Signing out user globally");

      GlobalSignOutRequest signOutRequest =
          GlobalSignOutRequest.builder()
              .accessToken(accessToken)
              .build();

      GlobalSignOutResponse signOutResponse = cognitoClient.globalSignOut(signOutRequest);

      Map<String, Object> response = new HashMap<>();
      response.put("message", "Logout successful");

      return ApiResponse.success(response);

    } catch (CognitoIdentityProviderException e) {
      log.error("Cognito error during logout: {}", e.awsErrorDetails().errorMessage(), e);
      return ApiResponse.unauthorized(e.awsErrorDetails().errorMessage());
    } catch (Exception e) {
      log.error("Error during logout", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
