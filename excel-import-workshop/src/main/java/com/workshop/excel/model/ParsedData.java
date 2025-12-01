package com.workshop.excel.model;

import com.workshop.excel.util.ExcelParser.CourseRow;
import com.workshop.excel.util.ExcelParser.StudentRow;
import java.util.List;

public class ParsedData {
  private List<StudentRow> students;
  private List<CourseRow> courses;
  private List<String> errors;
}
