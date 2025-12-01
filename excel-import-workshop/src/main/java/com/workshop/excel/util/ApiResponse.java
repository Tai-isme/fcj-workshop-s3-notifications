package com.workshop.excel.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.workshop.excel.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * Helper class để tạo API Gateway responses
 */
@Slf4j
public class ApiResponse {

    // Using JsonUtil centralizes Jackson configuration (e.g. JavaTimeModule)

    private static final Map<String, String> CORS_HEADERS = new HashMap<>(Map.of(
            "Content-Type", "application/json",
            "Access-Control-Allow-Origin", "*",
            "Access-Control-Allow-Headers", "Content-Type,X-Amz-Date,Authorization,X-Api-Key,X-Amz-Security-Token",
            "Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS"
    ));

    /**
     * Success response với data
     */
    public static APIGatewayProxyResponseEvent success(Object data) {
        return success(200, data);
    }

    /**
     * Success response với custom status code
     */
    public static APIGatewayProxyResponseEvent success(int statusCode, Object data) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("data", data);

                return new APIGatewayProxyResponseEvent()
                    .withStatusCode(statusCode)
                    .withHeaders(CORS_HEADERS)
                    .withBody(JsonUtil.toJson(body));
        } catch (RuntimeException e) {
            log.error("Error serializing response", e);
            return error(500, "Internal server error");
        }
    }

    /**
     * Created response (201)
     */
    public static APIGatewayProxyResponseEvent created(Object data) {
        return success(201, data);
    }

    /**
     * No content response (204)
     */
    public static APIGatewayProxyResponseEvent noContent() {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(204)
                .withHeaders(CORS_HEADERS);
    }

    /**
     * OPTIONS preflight response (200)
     */
    public static APIGatewayProxyResponseEvent options() {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(200)
                .withHeaders(CORS_HEADERS)
                .withBody("");
    }

    /**
     * Error response
     */
    public static APIGatewayProxyResponseEvent error(int statusCode, String message) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("success", false);
            body.put("error", message);

                return new APIGatewayProxyResponseEvent()
                    .withStatusCode(statusCode)
                    .withHeaders(CORS_HEADERS)
                    .withBody(JsonUtil.toJson(body));
        } catch (RuntimeException e) {
            log.error("Error serializing error response", e);
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(500)
                    .withHeaders(CORS_HEADERS)
                    .withBody("{\"success\":false,\"error\":\"Internal server error\"}");
        }
    }

    /**
     * Bad request (400)
     */
    public static APIGatewayProxyResponseEvent badRequest(String message) {
        return error(400, message);
    }

    /**
     * Unauthorized (401)
     */
    public static APIGatewayProxyResponseEvent unauthorized(String message) {
        return error(401, message);
    }

    /**
     * Forbidden (403)
     */
    public static APIGatewayProxyResponseEvent forbidden(String message) {
        return error(403, message);
    }

    /**
     * Not found (404)
     */
    public static APIGatewayProxyResponseEvent notFound(String message) {
        return error(404, message);
    }

    /**
     * Internal server error (500)
     */
    public static APIGatewayProxyResponseEvent serverError(String message) {
        return error(500, message);
    }

    /**
     * Parse request body to object
     */
    public static <T> T parseBody(String body, Class<T> clazz) throws JsonProcessingException {
        try {
            return JsonUtil.fromJson(body, clazz);
        } catch (RuntimeException e) {
            // try to unwrap if caused by JsonProcessingException
            Throwable cause = e.getCause();
            if (cause instanceof JsonProcessingException) {
                throw (JsonProcessingException) cause;
            }
            // wrap into JsonProcessingException to keep backward compatibility
            throw new JsonProcessingException(e.getMessage(), e) {};
        }
    }
}