package com.workshop.excel.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.workshop.excel.model.ImportJobEntity;
import com.workshop.excel.repository.ImportJobRepository;
import com.workshop.excel.util.ApiResponse;
import com.workshop.excel.util.AuthUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@Slf4j
public class ListImportJobsHandler
    implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
  private static final int DEFAULT_LIMIT = 20;
  private static final int MAX_LIMIT = 100;

  private final ImportJobRepository jobRepository;

  public ListImportJobsHandler() {
    this.jobRepository = new ImportJobRepository();
  }

  @Override
  public APIGatewayProxyResponseEvent handleRequest(
      APIGatewayProxyRequestEvent input, Context context) {
    log.info("Listing import jobs");

    try {
      if (AuthUtil.getUserId(input).isEmpty()) {
        log.warn("Unauthorized attempt to list import jobs");
        return ApiResponse.forbidden("Unauthorized");
      }

      Map<String, String> queryParams = input.getQueryStringParameters();
      String limitParam = queryParams != null ? queryParams.get("limit") : null;
      int limit = DEFAULT_LIMIT;

      if (limitParam != null && !limitParam.isBlank()) {
        try {
          limit = Integer.parseInt(limitParam);
          if (limit <= 0 || limit > MAX_LIMIT) {
            log.warn(
                "Limit {} out of range, defaulting to {}",
                limitParam,
                DEFAULT_LIMIT);
            limit = DEFAULT_LIMIT;
          }
        } catch (NumberFormatException e) {
          log.warn(
              "Unable to parse limit '{}', defaulting to {}",
              limitParam,
              DEFAULT_LIMIT);
          limit = DEFAULT_LIMIT;
        }
      }

      String lastKey = queryParams != null ? queryParams.get("lastKey") : null;
      Map<String, AttributeValue> lastEvaluatedKey = null;
      if (lastKey != null && !lastKey.isBlank()) {
        lastEvaluatedKey = Map.of("jobId", AttributeValue.builder().s(lastKey).build());
      }

      log.info("Fetching import jobs with limit={} and lastKey={}", limit, lastKey);

      List<ImportJobEntity> jobs = jobRepository.listJobs(limit, lastEvaluatedKey);

      Map<String, Object> response = new HashMap<>();
      response.put("jobs", jobs);
      response.put("limit", limit);

      if (!jobs.isEmpty() && jobs.size() == limit) {
        String nextKey = jobs.get(jobs.size() - 1).getJobId();
        if (nextKey != null && !nextKey.isBlank()) {
          response.put("nextKey", nextKey);
        }
      }

      return ApiResponse.success(response);
    } catch (Exception e) {
      log.error("Error listing import jobs", e);
      return ApiResponse.serverError(e.getMessage());
    }
  }
}
