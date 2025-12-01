package com.workshop.excel.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.workshop.excel.util.ApiResponse;
import com.workshop.excel.util.AuthUtil;
import java.time.Duration;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Slf4j
public class GenerateImportUploadUrlHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Generating import upload URL");

    try {
      // Hard-coded user for simplicity
      String userId =
          AuthUtil.getUserId(input)
              .orElseThrow(() -> new RuntimeException("User not authenticated"));

      String userEmail = AuthUtil.getUserEmail(input).orElse("unknown@example.com");

      // Log user info
      context.getLogger().log("Import initiated by user: " + userId + " (" + userEmail + ")");

      @SuppressWarnings("unchecked")
      Map<String, String> body = ApiResponse.parseBody(input.getBody(), Map.class);
      String fileName = body.get("fileName");
      if (fileName == null || fileName.isEmpty()) {
        return ApiResponse.badRequest("fileName is required");
      }

      // Generate jobId and S3 key
      String jobId = UUID.randomUUID().toString();
      String s3Key = String.format("imports/%s/%s", jobId, fileName);

      log.info("Creating presigned URL for S3 key: {}", s3Key);

      String importBucket = System.getenv("IMPORT_BUCKET");

      // Create presigned URL (5 minutes)
      try (S3Presigner presigner = S3Presigner.create()) {
        PutObjectRequest putRequest =
            PutObjectRequest.builder()
                .bucket(importBucket)
                .key(s3Key)
                .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .metadata(
                    Map.of(
                        "jobId", jobId,
                        "uploadedBy", userId,
                        "fileName", fileName))
                .build();

        PresignedPutObjectRequest presignedRequest =
            presigner.presignPutObject(
                PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(5))
                    .putObjectRequest(putRequest)
                    .build());

        Map<String, Object> response = new HashMap<>();
        response.put("uploadUrl", presignedRequest.url().toString());
        response.put("jobId", jobId);
        response.put("s3Key", s3Key);
        response.put("fileName", fileName);
        response.put("uploadedBy", userId);
        response.put("expiresIn", 300);
        response.put("instructions", "Upload your Excel file using PUT request to the uploadUrl");
        
        // Return metadata that must be sent in upload request
        Map<String, String> requiredHeaders = new HashMap<>();
        requiredHeaders.put(
            "Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        requiredHeaders.put("x-amz-meta-jobid", jobId);
        requiredHeaders.put("x-amz-meta-uploadedby", userId);
        requiredHeaders.put("x-amz-meta-filename", fileName);
        response.put("requiredHeaders", requiredHeaders);

        return ApiResponse.success(response);
      }

    } catch (Exception e) {
      log.error("Error generating upload URL", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
