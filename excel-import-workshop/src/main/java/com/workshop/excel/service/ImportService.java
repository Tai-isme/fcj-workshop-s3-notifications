package com.workshop.excel.service;

import com.workshop.excel.model.*;
import com.workshop.excel.repository.*;
import com.workshop.excel.util.ExcelParser;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service quản lý import dữ liệu từ Excel với rollback all-or-nothing
 * Flow:
 * 1. Parse Excel (Students, Courses)
 * 2. Save courses
 * 3. Save students
 * 4. If any error -> rollback all
 */
@Slf4j
public class ImportService {
    private final StudentRepository studentRepo;
    private final CourseRepository courseRepo;
    private final ImportJobRepository jobRepo;

    // Tracking for rollback
    private final List<String> createdStudentIds = new ArrayList<>();
    private final List<String> createdCourseIds = new ArrayList<>();

    public ImportService() {
        this.studentRepo = new StudentRepository();
        this.courseRepo = new CourseRepository();
        this.jobRepo = new ImportJobRepository();
    }

    public ImportJobEntity processImport(String jobId, String fileName, String s3Key, 
                                          String uploadedBy, java.io.InputStream excelStream) {
        Instant startTime = Instant.now();
        ImportJobEntity job = ImportJobEntity.builder()
                .jobId(jobId)
                .fileName(fileName)
                .s3Key(s3Key)
                .status("PROCESSING")
                .createdAt(Instant.now())
                .startedAt(startTime)
                .updatedAt(Instant.now())
                .errors(new ArrayList<>())
                .build();

        try {
            jobRepo.save(job);
            log.info("Starting import job: {}", jobId);

            // Step 1: Parse Excel
            ExcelParser.ParsedData parsedData = ExcelParser.parse(excelStream);
            if (!parsedData.getErrors().isEmpty()) {
                throw new RuntimeException("Parse errors: " + String.join("; ", parsedData.getErrors()));
            }

            int totalRecords = parsedData.getStudents().size() + parsedData.getCourses().size();
            job.setTotalRecords(totalRecords);
            job.setProcessedRecords(0);
            jobRepo.save(job);

            // Step 2: Process Courses

            log.info("Processing {} courses...", parsedData.getCourses().size());
            for (ExcelParser.CourseRow row : parsedData.getCourses()) {
                try {
                    String courseId = UUID.randomUUID().toString();
                    CourseEntity course = CourseEntity.builder()
                            .courseId(courseId)
                            .courseCode(row.getCourseCode())
                            .courseName(row.getCourseName())
                            .description(row.getDescription())
                            .duration(row.getDuration())
                            .durationInSessions(row.getDurationInSessions())
                            .level(row.getLevel())
                            .price(row.getPrice())
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build();

                    courseRepo.save(course);
                    createdCourseIds.add(courseId);
                    log.info("Created new course: {} -> {}", row.getCourseCode(), courseId);
                } catch (Exception e) {
                    log.error("Failed to process course row {}", row.getRowNumber(), e);
                    throw new RuntimeException("Failed at Courses row " + row.getRowNumber() + ": " + e.getMessage(), e);
                }
            }

            // Step 3: Process Students


            log.info("Processing {} students...", parsedData.getStudents().size());
            for (ExcelParser.StudentRow row : parsedData.getStudents()) {
                try {
                    String studentId = UUID.randomUUID().toString();
                    StudentEntity student = StudentEntity.builder()
                            .studentId(studentId)
                            .email(row.getEmail())
                            .name(row.getName())
                            .phoneNumber(row.getPhoneNumber())
                            .studentCode(row.getStudentCode())
                            .major(row.getMajor())
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build();

                    studentRepo.save(student);
                    createdStudentIds.add(studentId);
                    log.info("Created new student: {} -> {}", row.getEmail(), studentId);
                } catch (Exception e) {
                    log.error("Failed to process student row {}", row.getRowNumber(), e);
                    throw new RuntimeException("Failed at Students row " + row.getRowNumber() + ": " + e.getMessage(), e);
                }
            }

            // Success
            job.setStatus("COMPLETED");
            job.setProcessedRecords(totalRecords);
            job.setSuccessRecords(totalRecords);
            job.setFailedRecords(0);
            job.setCompletedAt(Instant.now());
            job.setUpdatedAt(Instant.now());
            job.setSummary(Map.of(
                    "students", parsedData.getStudents().size(),
                    "courses", parsedData.getCourses().size()
            ));
            jobRepo.save(job);

            log.info("Import job completed successfully: {}", jobId);
            return job;

        } catch (Exception e) {
            log.error("Import job failed: {}", jobId, e);
            
            // Rollback all
            rollbackAll();

            job.setStatus("FAILED");
            job.setCompletedAt(Instant.now());
            job.setUpdatedAt(Instant.now());
            job.setErrors(List.of(e.getMessage()));
            jobRepo.save(job);

            throw new RuntimeException("Import failed and rolled back: " + e.getMessage(), e);
        }
    }

    private void rollbackAll() {
        log.warn("Starting rollback...");

        // Rollback students
        if (!createdStudentIds.isEmpty()) {
            log.info("Rolling back {} students", createdStudentIds.size());
            studentRepo.batchDelete(createdStudentIds);
        }

        // Rollback courses
        if (!createdCourseIds.isEmpty()) {
            log.info("Rolling back {} courses", createdCourseIds.size());
            for (String courseId : createdCourseIds) {
                try {
                    courseRepo.delete(courseId);
                } catch (Exception e) {
                    log.error("Failed to rollback course: {}", courseId, e);
                }
            }
        }

        log.warn("Rollback completed");
    }
}
