package com.workshop.excel.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.S3Event;
import com.workshop.excel.config.S3Config;
import com.workshop.excel.model.ImportJobEntity;
import com.workshop.excel.repository.ImportJobRepository;
import com.workshop.excel.service.ImportService;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import java.io.InputStream;
import java.time.Instant;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

@Slf4j
public class ImportS3TriggerHandler implements RequestHandler<S3Event, String> {
    private final S3Client s3;
    private final ImportService importService;
    private final ImportJobRepository jobRepo;

    public ImportS3TriggerHandler() {
        this.s3 = S3Config.getInstance();
        this.importService = new ImportService();
        this.jobRepo = new ImportJobRepository();
    }

    @Override
    public String handleRequest(S3Event event, Context context) {
        log.info("S3 Event received: {}", event);

        try {
            // Get S3 event details
            String bucketName = event.getRecords().get(0).getS3().getBucket().getName();
            String s3Key = event.getRecords().get(0).getS3().getObject().getKey();
            
            log.info("Processing import from S3: bucket={}, key={}", bucketName, s3Key);

            // Extract jobId from S3 key (format: imports/{jobId}/{fileName})
            String[] keyParts = s3Key.split("/");
            if (keyParts.length < 3) {
                log.error("Invalid S3 key format: {}", s3Key);
                return "ERROR: Invalid S3 key format";
            }
            
            String jobId = keyParts[1];
            String fileName = keyParts[2];
            
            log.info("Import job: jobId={}, fileName={}", jobId, fileName);

            // Get object metadata to extract uploadedBy
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            ResponseInputStream<GetObjectResponse> s3Object = s3.getObject(getRequest);
            GetObjectResponse metadata = s3Object.response();
            String uploadedBy = metadata.metadata().getOrDefault("uploadedby", "system"); // Note: S3 lowercases keys
            s3Object.close();

            // Create initial job record
            ImportJobEntity job = ImportJobEntity.builder()
                    .jobId(jobId)
                    .fileName(fileName)
                    .s3Key(s3Key)
                    .uploadedBy(uploadedBy)
                    .status("PENDING")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();
            jobRepo.save(job);

            // Download and process Excel file
            log.info("Downloading Excel file from S3...");
            GetObjectRequest downloadRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();
            try (InputStream excelStream = s3.getObject(downloadRequest)) {
                // Process import
                ImportJobEntity result = importService.processImport(
                        jobId, fileName, s3Key, uploadedBy, excelStream
                );
                
                log.info("Import completed: jobId={}, status={}", jobId, result.getStatus());
                return "SUCCESS: " + jobId;
            }

        } catch (Exception e) {
            log.error("Error processing S3 import event", e);
            return "ERROR: " + e.getMessage();
        }
    }
}
