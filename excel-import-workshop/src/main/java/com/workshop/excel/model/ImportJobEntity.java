package com.workshop.excel.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportJobEntity {
  private String jobId;
  private String fileName;
  private String s3Key;
  private String uploadedBy;
  private String status;
  private Integer totalRecords;
  private Integer processedRecords;
  private Integer successRecords;
  private Integer failedRecords;
  private Map<String, Object> summary;
  private List<String> errors;
  private Instant createdAt;
  private Instant startedAt;
  private Instant completedAt;
  private Instant updatedAt;
}
