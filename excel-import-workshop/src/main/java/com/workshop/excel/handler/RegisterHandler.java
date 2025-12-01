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
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CognitoIdentityProviderException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.SignUpRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.SignUpResponse;

@Slf4j
public class RegisterHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
  private final CognitoIdentityProviderClient cognitoClient;
  private final String clientId;

  public RegisterHandler() {
    this.cognitoClient = CognitoConfig.getInstance();
    this.clientId = CognitoConfig.getUserPoolClientId();
  }

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Processing user registration");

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

      log.info("Registering user: {}", email);

      SignUpRequest signUpRequest =
          SignUpRequest.builder()
              .clientId(clientId)
              .username(email)
              .password(password)
              .userAttributes(AttributeType.builder().name("email").value(email).build())
              .build();

      SignUpResponse signUpResponse = cognitoClient.signUp(signUpRequest);

      Map<String, Object> response = new HashMap<>();
      response.put("message", "User registered successfully. Please check your email for confirmation code.");
      response.put("userSub", signUpResponse.userSub());
      response.put("userConfirmed", signUpResponse.userConfirmed());

      return ApiResponse.success(response);

    } catch (CognitoIdentityProviderException e) {
      log.error("Cognito error during registration: {}", e.awsErrorDetails().errorMessage(), e);
      return ApiResponse.badRequest(e.awsErrorDetails().errorMessage());
    } catch (Exception e) {
      log.error("Error during registration", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
