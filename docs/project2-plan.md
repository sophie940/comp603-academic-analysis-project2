# Project 2 Development Plan

## Project continuation

Project 2 extends the Project 1 Intelligent Academic Performance Analysis and Retake Planning System. The current GPA calculation, What-if Analysis and Retake Planning services remain the business foundation. Project 2 adds a graphical interface and database persistence without changing the core academic rules unless the lecturer confirms a new requirement.

## Proposed architecture

```text
GUI (Swing or JavaFX)
        |
Application / Service layer
        |
Domain and calculation classes
        |
DAO layer
        |
Apache Derby Embedded
```

The GUI must not contain SQL or GPA calculation logic. Services should coordinate the workflow, while DAO classes should own database access.

## Proposed Project 2 features

### Essential

1. Display and edit academic records through a GUI.
2. Import academic records from CSV.
3. Import the study programme from XLSX.
4. View Overall GPA.
5. View Major/Relevant-course GPA.
6. Run Overall and Major/Relevant What-if Analysis.
7. Generate Overall and Major/Relevant Retake Plans.
8. Store and reload data using Derby Embedded.
9. Provide clear navigation, return, exit and invalid-input feedback.

### Desirable or later

1. PDF/OCR import.
2. External web scraping.
3. Future-grade prediction.
4. External LLM or multi-agent integration.

These features should not delay the GUI, Derby, DAO, testing and persistence requirements.

## Proposed DAO layer

Initial candidates:

- `AcademicRecordDAO`
- `StudyProgrammeDAO`
- `ProgrammeCourseDAO`
- `AnalysisReportDAO` if report history is required

Each DAO should provide meaningful create, read, update and delete or clear operations. The final list should be confirmed after the lecturer confirms the Project 2 database requirements.

## Proposed database entities

### Academic records

Possible fields: record ID, course code, course name, credits and grade.

### Programme courses

Possible fields: course code, course name, credits, category and relevant flag.

### Analysis reports

Optional fields: report ID, scope, target GPA, expected retake grade, projected GPA, status, created time and selected courses.

## Proposed design patterns

- DAO: centralises Derby access and keeps SQL outside the GUI and services.
- Strategy: only if alternative retake-planning algorithms are genuinely required.
- Observer: only if a GPA or record update must refresh multiple GUI views automatically.

Do not add a pattern only to increase the class count.

## Implementation order

1. Confirm Project 2 requirements, GUI technology and JUnit version with the lecturer.
2. Create the Project 2 Git branch and record the baseline.
3. Design and review the database schema.
4. Add Derby Embedded and automatic schema creation.
5. Implement and test DAO classes.
6. Connect existing GPA, What-if and Retake Planning services to DAO data.
7. Build the GUI navigation and academic-record workflow.
8. Add GPA, What-if, Retake Planning and export screens.
9. Add invalid-input, restart-persistence and integration tests.
10. Update class diagrams, report, AI Usage Log, video and contribution report.

## Decisions still requiring lecturer confirmation

- Swing or JavaFX;
- JUnit 4 or another required version;
- exact Derby version and database operations;
- whether PDF remains optional;
- whether separate teacher and student workflows are required for this project topic;
- exact Project 2 report template and deadline.
