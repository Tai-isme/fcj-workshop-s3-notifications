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
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthFlowType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CognitoIdentityProviderException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InitiateAuthRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InitiateAuthResponse;

@Slf4j
public class LoginHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
  private final CognitoIdentityProviderClient cognitoClient;
  private final String clientId;

  public LoginHandler() {
    this.cognitoClient = CognitoConfig.getInstance();
    this.clientId = CognitoConfig.getUserPoolClientId();
  }

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Processing user login");

    try {
      @SuppressWarnings("unchecked")
      Map<String, String> body = ApiResponse.parseBody(input.getBody(), Map.class);

      String email = body.get("email");
      String password = body.get("password");

      if (email == null || email.isEmpty()) {
        return ApiResponse.badRequest("email is required");
      }
      if (password == null || password.isEmpty()) {
        return ApiResponse.badRequest("password is required");
      }

      log.info("Authenticating user: {}", email);

      Map<String, String> authParams = new HashMap<>();
      authParams.put("USERNAME", email);
      authParams.put("PASSWORD", password);

      InitiateAuthRequest authRequest =
          InitiateAuthRequest.builder()
              .clientId(clientId)
              .authFlow(AuthFlowType.USER_PASSWORD_AUTH)
              .authParameters(authParams)
              .build();

      InitiateAuthResponse authResponse = cognitoClient.initiateAuth(authRequest);

      Map<String, Object> response = new HashMap<>();
      response.put("message", "Login successful");
      response.put("idToken", authResponse.authenticationResult().idToken());
      response.put("accessToken", authResponse.authenticationResult().accessToken());
      response.put("refreshToken", authResponse.authenticationResult().refreshToken());
      response.put("expiresIn", authResponse.authenticationResult().expiresIn());
      response.put("tokenType", authResponse.authenticationResult().tokenType());

      return ApiResponse.success(response);

    } catch (CognitoIdentityProviderException e) {
      log.error("Cognito error during login: {}", e.awsErrorDetails().errorMessage(), e);
      return ApiResponse.unauthorized(e.awsErrorDetails().errorMessage());
    } catch (Exception e) {
      log.error("Error during login", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
