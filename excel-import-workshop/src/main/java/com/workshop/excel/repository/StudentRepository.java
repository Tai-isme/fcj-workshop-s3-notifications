package com.workshop.excel.repository;

import com.workshop.excel.config.DynamoDbConfig;
import com.workshop.excel.model.StudentEntity;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@Slf4j
public class StudentRepository {
  private final DynamoDbClient db;
  private final String tableName;

  public StudentRepository() {
    this.db = DynamoDbConfig.getInstance();
    this.tableName = System.getenv("STUDENTS_TABLE");
  }

  public void save(StudentEntity entity) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put("studentId", AttributeValue.builder().s(entity.getStudentId()).build());
    item.put("email", AttributeValue.builder().s(entity.getEmail()).build());
    item.put("name", AttributeValue.builder().s(entity.getName()).build());
    if (entity.getPhoneNumber() != null)
      item.put("phoneNumber", AttributeValue.builder().s(entity.getPhoneNumber()).build());
    if (entity.getStudentCode() != null)
      item.put("studentCode", AttributeValue.builder().s(entity.getStudentCode()).build());
    if (entity.getMajor() != null)
      item.put("major", AttributeValue.builder().s(entity.getMajor()).build());
    item.put("createdAt", AttributeValue.builder().s(entity.getCreatedAt().toString()).build());
    item.put("updatedAt", AttributeValue.builder().s(entity.getUpdatedAt().toString()).build());

    db.putItem(PutItemRequest.builder().tableName(tableName).item(item).build());
    log.info("Student saved: {}", entity.getStudentId());
  }

  public void batchSave(List<StudentEntity> entities) {
    if (entities.isEmpty()) return;

    List<WriteRequest> writeRequests =
        entities.stream()
            .map(
                entity -> {
                  Map<String, AttributeValue> item = new HashMap<>();
                  item.put("studentId", AttributeValue.builder().s(entity.getStudentId()).build());
                  item.put("email", AttributeValue.builder().s(entity.getEmail()).build());
                  item.put("name", AttributeValue.builder().s(entity.getName()).build());
                  if (entity.getPhoneNumber() != null)
                    item.put(
                        "phoneNumber", AttributeValue.builder().s(entity.getPhoneNumber()).build());
                  if (entity.getStudentCode() != null)
                    item.put(
                        "studentCode", AttributeValue.builder().s(entity.getStudentCode()).build());
                  if (entity.getMajor() != null)
                    item.put("major", AttributeValue.builder().s(entity.getMajor()).build());
                  item.put(
                      "createdAt",
                      AttributeValue.builder().s(entity.getCreatedAt().toString()).build());
                  item.put(
                      "updatedAt",
                      AttributeValue.builder().s(entity.getUpdatedAt().toString()).build());

                  return WriteRequest.builder()
                      .putRequest(PutRequest.builder().item(item).build())
                      .build();
                })
            .collect(Collectors.toList());

    // Batch write có giới hạn 25 items
    for (int i = 0; i < writeRequests.size(); i += 25) {
      List<WriteRequest> batch = writeRequests.subList(i, Math.min(i + 25, writeRequests.size()));
      db.batchWriteItem(
          BatchWriteItemRequest.builder().requestItems(Map.of(tableName, batch)).build());
    }
    log.info("Batch saved {} students", entities.size());
  }

  public Optional<StudentEntity> findById(String studentId) {
    GetItemResponse response =
        db.getItem(
            GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("studentId", AttributeValue.builder().s(studentId).build()))
                .build());

    return response.hasItem() ? Optional.of(mapToEntity(response.item())) : Optional.empty();
  }

  public Optional<StudentEntity> findByEmail(String email) {
    QueryResponse response =
        db.query(
            QueryRequest.builder()
                .tableName(tableName)
                .indexName("email-index")
                .keyConditionExpression("email = :email")
                .expressionAttributeValues(
                    Map.of(":email", AttributeValue.builder().s(email).build()))
                .build());

    return response.hasItems() && !response.items().isEmpty()
        ? Optional.of(mapToEntity(response.items().get(0)))
        : Optional.empty();
  }

  public Optional<StudentEntity> findByStudentCode(String studentCode) {
    QueryResponse response =
        db.query(
            QueryRequest.builder()
                .tableName(tableName)
                .indexName("studentCode-index")
                .keyConditionExpression("studentCode = :studentCode")
                .expressionAttributeValues(
                    Map.of(":studentCode", AttributeValue.builder().s(studentCode).build()))
                .build());

    return response.hasItems() && !response.items().isEmpty()
        ? Optional.of(mapToEntity(response.items().get(0)))
        : Optional.empty();
  }

  public void batchDelete(List<String> studentIds) {
    if (studentIds.isEmpty()) return;

    List<WriteRequest> deleteRequests =
        studentIds.stream()
            .map(
                id ->
                    WriteRequest.builder()
                        .deleteRequest(
                            DeleteRequest.builder()
                                .key(Map.of("studentId", AttributeValue.builder().s(id).build()))
                                .build())
                        .build())
            .collect(Collectors.toList());

    for (int i = 0; i < deleteRequests.size(); i += 25) {
      List<WriteRequest> batch = deleteRequests.subList(i, Math.min(i + 25, deleteRequests.size()));
      db.batchWriteItem(
          BatchWriteItemRequest.builder().requestItems(Map.of(tableName, batch)).build());
    }
    log.info("Batch deleted {} students", studentIds.size());
  }

  private StudentEntity mapToEntity(Map<String, AttributeValue> item) {
    return StudentEntity.builder()
        .studentId(item.get("studentId").s())
        .email(item.get("email").s())
        .name(item.get("name").s())
        .phoneNumber(item.containsKey("phoneNumber") ? item.get("phoneNumber").s() : null)
        .studentCode(item.containsKey("studentCode") ? item.get("studentCode").s() : null)
        .major(item.containsKey("major") ? item.get("major").s() : null)
        .createdAt(Instant.parse(item.get("createdAt").s()))
        .updatedAt(Instant.parse(item.get("updatedAt").s()))
        .build();
  }
}
