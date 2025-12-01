package com.workshop.excel.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workshop.excel.config.DynamoDbConfig;
import com.workshop.excel.model.ImportJobEntity;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@Slf4j
public class ImportJobRepository {
  private final DynamoDbClient db;
  private final String tableName;
  private final ObjectMapper mapper = new ObjectMapper();

  public ImportJobRepository() {
    this.db = DynamoDbConfig.getInstance();
    this.tableName = System.getenv("IMPORT_JOBS_TABLE");
  }

  public void save(ImportJobEntity entity) {
    try {
      Map<String, AttributeValue> item = new HashMap<>();
      item.put("jobId", AttributeValue.builder().s(entity.getJobId()).build());
      item.put("fileName", AttributeValue.builder().s(entity.getFileName()).build());
      item.put("s3Key", AttributeValue.builder().s(entity.getS3Key()).build());
      item.put("status", AttributeValue.builder().s(entity.getStatus()).build());
      if (entity.getTotalRecords() != null)
        item.put(
            "totalRecords",
            AttributeValue.builder().n(String.valueOf(entity.getTotalRecords())).build());
      if (entity.getProcessedRecords() != null)
        item.put(
            "processedRecords",
            AttributeValue.builder().n(String.valueOf(entity.getProcessedRecords())).build());
      if (entity.getSuccessRecords() != null)
        item.put(
            "successRecords",
            AttributeValue.builder().n(String.valueOf(entity.getSuccessRecords())).build());
      if (entity.getFailedRecords() != null)
        item.put(
            "failedRecords",
            AttributeValue.builder().n(String.valueOf(entity.getFailedRecords())).build());
      if (entity.getSummary() != null)
        item.put(
            "summary",
            AttributeValue.builder().s(mapper.writeValueAsString(entity.getSummary())).build());
      // DynamoDB does not allow empty string sets, so only add if errors list is not empty
      if (entity.getErrors() != null && !entity.getErrors().isEmpty()) {
        item.put("errors", AttributeValue.builder().ss(entity.getErrors()).build());
      }
      item.put("createdAt", AttributeValue.builder().s(entity.getCreatedAt().toString()).build());
      if (entity.getStartedAt() != null)
        item.put("startedAt", AttributeValue.builder().s(entity.getStartedAt().toString()).build());
      if (entity.getCompletedAt() != null)
        item.put(
            "completedAt", AttributeValue.builder().s(entity.getCompletedAt().toString()).build());
      item.put("updatedAt", AttributeValue.builder().s(entity.getUpdatedAt().toString()).build());

      db.putItem(PutItemRequest.builder().tableName(tableName).item(item).build());
      log.info("ImportJob saved: {}", entity.getJobId());
    } catch (Exception e) {
      log.error("Error saving import job", e);
      throw new RuntimeException("Failed to save import job", e);
    }
  }

  public Optional<ImportJobEntity> findById(String jobId) {
    GetItemResponse response =
        db.getItem(
            GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("jobId", AttributeValue.builder().s(jobId).build()))
                .build());

    return response.hasItem() ? Optional.of(mapToEntity(response.item())) : Optional.empty();
  }

  public List<ImportJobEntity> findAll() {
    ScanResponse response = db.scan(ScanRequest.builder().tableName(tableName).limit(100).build());
    return response.items().stream().map(this::mapToEntity).collect(Collectors.toList());
  }

  public List<ImportJobEntity> listJobs(int limit, Map<String, AttributeValue> lastEvaluatedKey) {
    ScanRequest.Builder scanBuilder = ScanRequest.builder().tableName(tableName).limit(limit);

    if (lastEvaluatedKey != null) {
      scanBuilder.exclusiveStartKey(lastEvaluatedKey);
    }

    ScanResponse response = db.scan(scanBuilder.build());

    // Convert to entities and sort by createdAt descending (newest first)
    List<ImportJobEntity> jobs =
        response.items().stream()
            .map(this::mapToEntity)
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .collect(Collectors.toList());

    return jobs;
  }

  @SuppressWarnings("unchecked")
  private ImportJobEntity mapToEntity(Map<String, AttributeValue> item) {
    try {
      return ImportJobEntity.builder()
          .jobId(item.get("jobId").s())
          .fileName(item.get("fileName").s())
          .s3Key(item.get("s3Key").s())
          .status(item.get("status").s())
          .totalRecords(
              item.containsKey("totalRecords")
                  ? Integer.parseInt(item.get("totalRecords").n())
                  : null)
          .processedRecords(
              item.containsKey("processedRecords")
                  ? Integer.parseInt(item.get("processedRecords").n())
                  : null)
          .successRecords(
              item.containsKey("successRecords")
                  ? Integer.parseInt(item.get("successRecords").n())
                  : null)
          .failedRecords(
              item.containsKey("failedRecords")
                  ? Integer.parseInt(item.get("failedRecords").n())
                  : null)
          .summary(
              item.containsKey("summary")
                  ? mapper.readValue(item.get("summary").s(), Map.class)
                  : null)
          .errors(item.containsKey("errors") ? new ArrayList<>(item.get("errors").ss()) : null)
          .createdAt(Instant.parse(item.get("createdAt").s()))
          .startedAt(
              item.containsKey("startedAt") ? Instant.parse(item.get("startedAt").s()) : null)
          .completedAt(
              item.containsKey("completedAt") ? Instant.parse(item.get("completedAt").s()) : null)
          .updatedAt(Instant.parse(item.get("updatedAt").s()))
          .build();
    } catch (Exception e) {
      log.error("Error mapping import job", e);
      throw new RuntimeException("Failed to map import job", e);
    }
  }
}
