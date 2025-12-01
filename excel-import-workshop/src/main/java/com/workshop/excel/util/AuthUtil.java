package com.workshop.excel.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Utility for extracting authenticated user information from API Gateway requests */
public class AuthUtil {

  /** Extract user ID (Cognito sub) from request context */
  public static Optional<String> getUserId(APIGatewayProxyRequestEvent event) {
    try {
      if (event == null || event.getRequestContext() == null) return Optional.empty();

      Map<String, Object> authorizer = event.getRequestContext().getAuthorizer();
      if (authorizer == null) {
        return Optional.empty();
      }

      Map<String, Object> claims = (Map<String, Object>) authorizer.get("claims");
      if (claims == null) {
        return Optional.empty();
      }

      String sub = (String) claims.get("sub");
      return Optional.ofNullable(sub);

    } catch (Exception e) {
      return Optional.empty();
    }
  }

  /** Extract user email from request context */
  public static Optional<String> getUserEmail(APIGatewayProxyRequestEvent event) {
    try {
      if (event == null || event.getRequestContext() == null) return Optional.empty();

      Map<String, Object> authorizer = event.getRequestContext().getAuthorizer();
      if (authorizer == null) {
        return Optional.empty();
      }

      Map<String, Object> claims = (Map<String, Object>) authorizer.get("claims");
      if (claims == null) {
        return Optional.empty();
      }

      String email = (String) claims.get("email");
      return Optional.ofNullable(email);

    } catch (Exception e) {
      return Optional.empty();
    }
  }

  /** Extract custom role from request context */
  public static Optional<String> getUserRole(APIGatewayProxyRequestEvent event) {
    try {
      if (event == null || event.getRequestContext() == null) return Optional.empty();

      Map<String, Object> authorizer = event.getRequestContext().getAuthorizer();
      if (authorizer == null) {
        return Optional.empty();
      }

      Map<String, Object> claims = (Map<String, Object>) authorizer.get("claims");
      if (claims == null) {
        return Optional.empty();
      }

      String role = (String) claims.get("custom:role");
      return Optional.ofNullable(role);

    } catch (Exception e) {
      return Optional.empty();
    }
  }
}
