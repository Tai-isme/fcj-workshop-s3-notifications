package com.workshop.excel.repository;

import com.workshop.excel.config.DynamoDbConfig;
import com.workshop.excel.model.CourseEntity;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.time.Instant;
import java.util.*;

@Slf4j
public class CourseRepository {
    private final DynamoDbClient db;
    private final String tableName;

    public CourseRepository() {
        this.db = DynamoDbConfig.getInstance();
        this.tableName = System.getenv("COURSES_TABLE");
    }

    public void save(CourseEntity entity) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("courseId", AttributeValue.builder().s(entity.getCourseId()).build());
        item.put("courseName", AttributeValue.builder().s(entity.getCourseName()).build());
        item.put("courseCode", AttributeValue.builder().s(entity.getCourseCode()).build());
        item.put("description", AttributeValue.builder().s(entity.getDescription()).build());
        item.put("duration", AttributeValue.builder().n(String.valueOf(entity.getDuration())).build());
        if (entity.getDurationInSessions() != null) item.put("durationInSessions", AttributeValue.builder().n(String.valueOf(entity.getDurationInSessions())).build());
        if (entity.getLevel() != null && !entity.getLevel().isEmpty()) item.put("level", AttributeValue.builder().s(entity.getLevel()).build());
        if (entity.getPrice() != null) item.put("price", AttributeValue.builder().n(String.valueOf(entity.getPrice())).build());
        item.put("createdAt", AttributeValue.builder().s(entity.getCreatedAt().toString()).build());
        item.put("updatedAt", AttributeValue.builder().s(entity.getUpdatedAt().toString()).build());

        db.putItem(PutItemRequest.builder().tableName(tableName).item(item).build());
        log.info("Course saved: {}", entity.getCourseId());
    }

    public Optional<CourseEntity> findById(String courseId) {
        GetItemResponse response = db.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("courseId", AttributeValue.builder().s(courseId).build()))
                .build());

        return response.hasItem() ? Optional.of(mapToEntity(response.item())) : Optional.empty();
    }

    public Optional<CourseEntity> findByCourseCode(String courseCode) {
        QueryResponse response = db.query(QueryRequest.builder()
                .tableName(tableName)
                .indexName("courseCode-index")
                .keyConditionExpression("courseCode = :courseCode")
                .expressionAttributeValues(Map.of(":courseCode", AttributeValue.builder().s(courseCode).build()))
                .build());

        return response.hasItems() && !response.items().isEmpty() 
                ? Optional.of(mapToEntity(response.items().get(0))) 
                : Optional.empty();
    }

    public void delete(String courseId) {
        db.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("courseId", AttributeValue.builder().s(courseId).build()))
                .build());
        log.info("Course deleted: {}", courseId);
    }

    private CourseEntity mapToEntity(Map<String, AttributeValue> item) {
        return CourseEntity.builder()
                .courseId(item.get("courseId").s())
                .courseName(item.get("courseName").s())
                .courseCode(item.get("courseCode").s())
                .description(item.get("description").s())
                .duration(Integer.parseInt(item.get("duration").n()))
                .durationInSessions(item.containsKey("durationInSessions") ? Integer.parseInt(item.get("durationInSessions").n()) : null)
                .level(item.containsKey("level") ? item.get("level").s() : null)
                .price(item.containsKey("price") ? Long.parseLong(item.get("price").n()) : null)
                .createdAt(Instant.parse(item.get("createdAt").s()))
                .updatedAt(Instant.parse(item.get("updatedAt").s()))
                .build();
    }

}