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
public class CourseEntity {
  private String courseId;
  private String courseName;
  private String courseCode;
  private String description;
  private Integer duration;
  private Integer durationInSessions;
  private String level;
  private Long price;
  private Instant createdAt;
  private Instant updatedAt;
}
