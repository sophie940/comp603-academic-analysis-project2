# Intelligent Academic Performance Analysis and Retake Planning System (Project 2)

A desktop Java Swing application backed by an embedded Apache Derby database, extending our Project 1 CLI system with a graphical user interface, persistent storage, layered architecture, design patterns, and a JUnit 4 automated test suite.

- **Course:** COMP603 / ENSE600 (2026 CJLU) — Assignment 2 (Project 2)
- **Group:** P03 — Qihe Feng (`26365873`) & Xinyan Zhao (`26365782`)
- **Repository:** `https://github.com/sophie940/comp603-academic-analysis-project2`

---

## Requirements

- **JDK 17+** (tested on JDK 17 / JDK 21)
- **Maven 3.9+**
- **Zero manual configuration:** Apache Derby runs in **Embedded mode** (`org.apache.derby:derby:10.14.2.0`), so no external database server or manual JAR setup is required.

Verify your environment:

```bash
java -version
mvn -version
```

---

## Build, Test, and Run

Run all commands from the project root directory (where `pom.xml` is located):

```bash
# Compile and run all 57 JUnit 4 tests (isolated test DBs under target/)
mvn clean test

# Launch the Swing GUI application (default)
mvn exec:java

# Optional: Launch the legacy Project 1 console interface (CUI)
mvn exec:java -Dexec.args="--cui"
```

Entry point: `edu.academic.analysis.Main`.

---

## Key Features (4-Tab Swing GUI)

1. **Academic Records & GPA (`RecordsPanel`)**
   - Live top KPI cards for **Overall GPA** (effective best attempt per course), **Major GPA**, **Recorded Attempts**, and **Failed Attempts**.
   - Real-time keyword search and failed-only filter.
   - Master-Detail workflow: click any table row to auto-fill the right-hand **Record Inspector** for editing, or add new course/retake attempts.
   - One-click **Load Sample Data**, **Import CSV**, and **Export CSV**.
2. **Study Programme (`ProgrammePanel`)**
   - Import `.xlsx` study programmes via `FileImporterFactory` (`ProgrammeXlsxImporter`).
   - Inline clickable checkboxes in the **Major / Relevant** column immediately persist to Derby and trigger live Major GPA updates across all tabs.
3. **What-If Diagnosis (`WhatIfPanel`)**
   - Switch between `OVERALL` and `MAJOR` GPA scopes, inspect per-course retake gains, one-click **Select Failed**, and simulate multi-course retake combinations.
4. **Retake Planner & History (`RetakePlannerPanel`)**
   - Configure and persist planning rules (`Scope`, `Max Courses`, `Pass Grade`, `Expected Grade`) in Derby (`SYSTEM_SETTINGS`).
   - Generate optimal retake recommendations to reach a target GPA, save/inspect/delete plan snapshots in `SAVED_PLANS`, and export clean `.txt` reports.
5. **In-App Quick Guide (`?`)**
   - Click the circular `?` button next to **Academic Studio** in the left sidebar for a quick usage overview.

---

## Embedded Apache Derby Database

`DBManager` automatically creates the local embedded database (`jdbc:derby:AcademicDB;create=true`) and initializes four tables on startup:

- `ACADEMIC_RECORDS` — stores all course attempts with an auto-generated identity primary key (`RECORD_ID`) so multiple retake attempts for the same course are preserved.
- `PROGRAMME_COURSES` — stores curriculum courses and `IS_RELEVANT` flags for Major GPA calculation.
- `SYSTEM_SETTINGS` — persists planning rules (`pass_grade`, `expected_retake_grade`, `max_retake_courses`, `gpa_scope`, and first-run `sample_seeded` marker).
- `SAVED_PLANS` — persists generated retake plan snapshots for historical review and deletion.

---

## Layered Architecture & Design Patterns

- **Layered separation:** `ui` (Swing views & shared `UiTheme`) → `service` (application workflows) → `dao` (Derby JDBC & transactions) → core Project 1 domain/calculation classes. GUI and service layers contain zero SQL.
- **DAO:** `AcademicRecordDao`, `ProgrammeDao`, `SettingsDao`, `PlanHistoryDao`, `ConnectionProvider` (every DAO method closes its acquired JDBC connection via `try-with-resources`).
- **Singleton:** `DBManager` centralizes the embedded Derby URL configuration and synchronized startup schema initialization.
- **Factory:** `FileImporterFactory` selects `AcademicRecordCsvImporter` (`.csv`), `ProgrammeXlsxImporter` (`.xlsx`), or graceful unsupported-format handling via `ProgrammePdfImporter` (`.pdf`).
- **Observer:** `AcademicDataListener` and `RecordProgrammeService` broadcast data mutations so all four Swing panels refresh automatically on the Swing EDT without direct panel-to-panel coupling.

---

## Sample Data & GPA Rules

Bundled sample files under `samples/`:

- `samples/academic-records.csv` (`courseCode,courseName,credits,grade`)
- `samples/study-programme.xlsx` (`courseCode | courseName | credits | category | relevant`)

GPA formula (5.0 scale):

- `grade < 60` → `0.0`
- `grade >= 60` → `grade * 0.1 - 5.0`

PDF/OCR parsing is intentionally out of scope (`ProgrammePdfImporter` is retained as a graceful unsupported-format handler guiding users to `.xlsx`).

---

## Project Structure

```text
pom.xml
README.md
docs/
samples/
src/main/java/edu/academic/analysis/
  ├── Main.java                       # Swing GUI / --cui entry point
  ├── dao/                            # DBManager, ConnectionProvider, 4 DAOs
  ├── service/                        # RecordProgrammeService, DiagnosisPlanService, Factory, Observer
  └── ui/                             # MainFrame, UiTheme, 4 Swing panels, PanelControls
src/test/java/edu/academic/analysis/  # 57 JUnit 4 tests across 9 test classes
```
