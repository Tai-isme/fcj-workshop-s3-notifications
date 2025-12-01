package com.workshop.excel.util;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Excel parser for multi-sheet import (Students, Teachers, Courses, Classes, Enrollments) Expected
 * sheet structure: - Students: email, name, phoneNumber, studentCode, major, cohort - Teachers:
 * email, name, phoneNumber, teacherCode, specialization, department - Courses: courseCode,
 * courseName, description, duration, durationInSessions, level, price - Classes: courseCode,
 * className, teacherEmail, schedule, room, startTime, durationPerSession, capacity, startDate,
 * endDate, enrollKey - Enrollments: studentEmail, courseCode_className, status, enrolledAt,
 * completedAt
 */
@Slf4j
public class ExcelParser {

  @Data
  @Builder
  public static class ParsedData {
    private List<StudentRow> students;
    private List<TeacherRow> teachers;
    private List<CourseRow> courses;
    private List<ClassRow> classes;
    private List<EnrollmentRow> enrollments;
    private List<String> errors;
  }

  @Data
  @Builder
  public static class StudentRow {
    private String email;
    private String name;
    private String phoneNumber;
    private String studentCode;
    private String major;
    private String cohort;
    private int rowNumber;
  }

  @Data
  @Builder
  public static class TeacherRow {
    private String email;
    private String name;
    private String phoneNumber;
    private String teacherCode;
    private String specialization;
    private String department;
    private int rowNumber;
  }

  @Data
  @Builder
  public static class CourseRow {
    private String courseCode;
    private String courseName;
    private String description;
    private Integer duration;
    private Integer durationInSessions;
    private String level;
    private Long price;
    private int rowNumber;
  }

  @Data
  @Builder
  public static class ClassRow {
    private String courseCode;
    private String className;
    private String teacherEmail;
    private String schedule;
    private String room;
    private String startTime;
    private Integer durationPerSession;
    private Integer capacity;
    private LocalDate startDate;
    private LocalDate endDate;
    private String enrollKey;
    private int rowNumber;
  }

  @Data
  @Builder
  public static class EnrollmentRow {
    private String studentEmail;
    private String courseCode_className; // Format: "CS101_CS101-01-2024"
    private String status; // PENDING_ACTIVATION, ACTIVE, ENROLLED, COMPLETED, DROPPED
    private java.time.Instant enrolledAt;
    private java.time.Instant completedAt;
    private int rowNumber;
  }

  public static ParsedData parse(InputStream inputStream) throws Exception {
    List<String> errors = new ArrayList<>();

    try (Workbook workbook = new XSSFWorkbook(inputStream)) {
      List<StudentRow> students = new ArrayList<>();
      List<CourseRow> courses = new ArrayList<>();
      
      Sheet studentSheet = workbook.getSheet("Students");
      if (studentSheet != null) {
        students = parseStudents(studentSheet, errors);
        log.info("Parsed {} students", students.size());
      } else {
        log.warn("Students sheet not found");
      }

      // Parse Courses sheet
      Sheet courseSheet = workbook.getSheet("Courses");
      if (courseSheet != null) {
        courses = parseCourses(courseSheet, errors);
        log.info("Parsed {} courses", courses.size());
      } else {
        log.warn("Courses sheet not found");
      }

      return ParsedData.builder().students(students).courses(courses).errors(errors).build();
    }
  }

  private static List<CourseRow> parseCourses(Sheet sheet, List<String> errors) {
    List<CourseRow> courses = new ArrayList<>();
    Row headerRow = sheet.getRow(0);
    if (headerRow == null) {
      errors.add("Courses sheet: Header row missing");
      return courses;
    }

    for (int i = 1; i <= sheet.getLastRowNum(); i++) {
      Row row = sheet.getRow(i);
      if (row == null || isRowEmpty(row)) continue;

      try {
        CourseRow course =
            CourseRow.builder()
                .courseCode(getCellValueAsString(row.getCell(0)))
                .courseName(getCellValueAsString(row.getCell(1)))
                .description(getCellValueAsString(row.getCell(2)))
                .duration(getCellValueAsInteger(row.getCell(3)))
                .durationInSessions(getCellValueAsInteger(row.getCell(4)))
                .level(getCellValueAsString(row.getCell(5)))
                .price(getCellValueAsLong(row.getCell(6)))
                .rowNumber(i + 1)
                .build();

        if (course.getCourseCode() == null || course.getCourseCode().isEmpty()) {
          errors.add(String.format("Courses row %d: Course code is required", i + 1));
          continue;
        }
        if (course.getCourseName() == null || course.getCourseName().isEmpty()) {
          errors.add(String.format("Courses row %d: Course name is required", i + 1));
          continue;
        }

        courses.add(course);
      } catch (Exception e) {
        errors.add(String.format("Courses row %d: Error parsing - %s", i + 1, e.getMessage()));
        log.error("Error parsing course row {}", i + 1, e);
      }
    }

    return courses;
  }

  private static List<StudentRow> parseStudents(Sheet sheet, List<String> errors) {
    List<StudentRow> students = new ArrayList<>();
    Row headerRow = sheet.getRow(0);
    if (headerRow == null) {
      errors.add("Students sheet: Header row missing");
      return students;
    }

    for (int i = 1; i <= sheet.getLastRowNum(); i++) {
      Row row = sheet.getRow(i);
      if (row == null || isRowEmpty(row)) continue;

      try {
        StudentRow student =
            StudentRow.builder()
                .email(getCellValueAsString(row.getCell(0)))
                .name(getCellValueAsString(row.getCell(1)))
                .phoneNumber(getCellValueAsString(row.getCell(2)))
                .studentCode(getCellValueAsString(row.getCell(3)))
                .major(getCellValueAsString(row.getCell(4)))
                .cohort(getCellValueAsString(row.getCell(5)))
                .rowNumber(i + 1)
                .build();

        // Validate required fields
        if (student.getEmail() == null || student.getEmail().isEmpty()) {
          errors.add(String.format("Students row %d: Email is required", i + 1));
          continue;
        }
        if (student.getName() == null || student.getName().isEmpty()) {
          errors.add(String.format("Students row %d: Name is required", i + 1));
          continue;
        }

        students.add(student);
      } catch (Exception e) {
        errors.add(String.format("Students row %d: Error parsing - %s", i + 1, e.getMessage()));
        log.error("Error parsing student row {}", i + 1, e);
      }
    }

    return students;
  }

  private static boolean isRowEmpty(Row row) {
    for (int i = 0; i < row.getLastCellNum(); i++) {
      Cell cell = row.getCell(i);
      if (cell != null && cell.getCellType() != CellType.BLANK) {
        return false;
      }
    }
    return true;
  }

  private static String getCellValueAsString(Cell cell) {
    if (cell == null) return null;
    switch (cell.getCellType()) {
      case STRING:
        return cell.getStringCellValue().trim();
      case NUMERIC:
        if (DateUtil.isCellDateFormatted(cell)) {
          return cell.getDateCellValue().toString();
        }
        return String.valueOf((long) cell.getNumericCellValue());
      case BOOLEAN:
        return String.valueOf(cell.getBooleanCellValue());
      case FORMULA:
        return cell.getCellFormula();
      default:
        return null;
    }
  }

  private static Integer getCellValueAsInteger(Cell cell) {
    if (cell == null) return null;
    if (cell.getCellType() == CellType.NUMERIC) {
      return (int) cell.getNumericCellValue();
    }
    if (cell.getCellType() == CellType.STRING) {
      try {
        return Integer.parseInt(cell.getStringCellValue().trim());
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  private static Long getCellValueAsLong(Cell cell) {
    if (cell == null) return null;
    if (cell.getCellType() == CellType.NUMERIC) {
      return (long) cell.getNumericCellValue();
    }
    if (cell.getCellType() == CellType.STRING) {
      try {
        return Long.parseLong(cell.getStringCellValue().trim());
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  private static LocalDate getCellValueAsDate(Cell cell) {
    if (cell == null) return null;
    if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
      return cell.getDateCellValue()
          .toInstant()
          .atZone(java.time.ZoneId.systemDefault())
          .toLocalDate();
    }
    if (cell.getCellType() == CellType.STRING) {
      try {
        return LocalDate.parse(cell.getStringCellValue().trim(), DateTimeFormatter.ISO_LOCAL_DATE);
      } catch (Exception e) {
        return null;
      }
    }
    return null;
  }

  private static java.time.Instant getCellValueAsInstant(Cell cell) {
    if (cell == null) return null;
    if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
      return cell.getDateCellValue().toInstant();
    }
    if (cell.getCellType() == CellType.STRING) {
      String value = cell.getStringCellValue().trim();
      if (value.isEmpty()) return null;
      try {
        // Try ISO 8601 format: 2024-01-15T10:30:00Z
        return java.time.Instant.parse(value);
      } catch (Exception e1) {
        try {
          // Try LocalDateTime format: 2024-01-15 10:30:00
          java.time.LocalDateTime ldt =
              java.time.LocalDateTime.parse(
                  value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
          return ldt.atZone(java.time.ZoneId.systemDefault()).toInstant();
        } catch (Exception e2) {
          try {
            // Try LocalDate format: 2024-01-15 (assume start of day)
            LocalDate ld = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
            return ld.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
          } catch (Exception e3) {
            return null;
          }
        }
      }
    }
    return null;
  }
}
