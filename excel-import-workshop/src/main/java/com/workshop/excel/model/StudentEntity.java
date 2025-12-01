package com.workshop.excel.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentEntity {
  private String studentId;
  private String email;
  private String name;
  private String phoneNumber;
  private String studentCode;
  private String major;
  private Instant createdAt;
  private Instant updatedAt;
}
