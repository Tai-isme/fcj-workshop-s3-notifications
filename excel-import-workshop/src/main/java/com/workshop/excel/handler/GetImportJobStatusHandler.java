package com.workshop.excel.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.workshop.excel.model.ImportJobEntity;
import com.workshop.excel.repository.ImportJobRepository;
import com.workshop.excel.util.ApiResponse;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class GetImportJobStatusHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final ImportJobRepository jobRepo;

    public GetImportJobStatusHandler() {
        this.jobRepo = new ImportJobRepository();
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        log.info("Getting import job status");

        try {
            // Validate path parameters exist
            if (input.getPathParameters() == null) {
                return ApiResponse.badRequest("Path parameters are required");
            }

            // Get jobId from path
            String jobId = input.getPathParameters().get("jobId");
            if (jobId == null || jobId.isEmpty()) {
                return ApiResponse.badRequest("jobId is required");
            }

            log.info("Fetching job: {}", jobId);

            ImportJobEntity job = jobRepo.findById(jobId)
                    .orElseThrow(() -> new RuntimeException("Import job not found: " + jobId));

            return ApiResponse.success(job);

        } catch (Exception e) {
            log.error("Error getting import job status", e);
            if (e.getMessage().contains("not found")) {
                return ApiResponse.notFound(e.getMessage());
            }
            return ApiResponse.serverError(e.getMessage());
        }
    }
}
