# Project 2 AI Usage Log

This log records actual GenAI use during Project 2. New entries should be added after each substantial AI interaction. Do not invent prompts or copy example entries as if they were historical use.

| No. | Stage | Tool | Prompt summary | AI output or assistance | Human decision and modification | Evidence |
|---:|---|---|---|---|---|---|
| 1 | Planning | OpenAI Codex | Review the Project 2 requirements and identify the next steps for extending the Project 1 GPA and retake-planning system. | Proposed GUI, Derby Embedded, DAO, testing, Git and a staged implementation plan. | Accepted the staged plan as a draft. No production code was changed. The team will confirm Swing/JavaFX, Derby and JUnit requirements with the lecturer. | `docs/project2-plan.md` |
| 2 | Repository setup | OpenAI Codex | Create a safe Project 2 working copy and Git branch structure while preserving the Project 1 baseline. | Created a local baseline commit, `project1-final` and `project2-dev` branches, and ignore rules. | Reviewed the branch names and kept the Project 1 source unchanged. | Git history |
| 3 | Repository & build setup | Antigravity (Gemini) | Review Project 1 codebase against Assignment 2 rubric, fix Git config/gitignore, and upgrade Maven to Derby Embedded + JUnit 4. | Identified that Project 1 used JUnit 5 (`junit-jupiter`) while Assignment 2 requires JUnit 4, and found tracked `build/` artifacts and missing `AcademicDB/` ignore rule. | Updated `.gitignore`, untracked `build/` jar, configured individual Git author (`Qihe Feng`), added `derby:10.14.2.0` and `junit:4.13.2` in `pom.xml`, and migrated all 5 existing test classes to JUnit 4. | Commit `2218068`, `pom.xml`, `src/test/java/` |
| 4 | Database schema & division | Antigravity (Gemini) | Design Derby Embedded 4-table schema and equal 50/50 pair division across GUI, Service, DAO, and JUnit 4 tests. | Proposed 4 tables (`ACADEMIC_RECORDS`, `PROGRAMME_COURSES`, `SYSTEM_SETTINGS`, `SAVED_PLANS`) and split ownership into Data/Records line (Qihe) and Diagnosis/Planner line (Xinyan). | Accepted the 4-table schema (using `GENERATED ALWAYS AS IDENTITY` for `ACADEMIC_RECORDS` to preserve multiple retake attempts) and rejected adding scanned-PDF OCR (Tika/Tesseract) to keep zero-manual-config compliance. | `docs/project2-ai-usage-log.md` |
| 5 | DAO implementation & testing | Antigravity (Gemini) | Implement `ConnectionProvider`, `AcademicRecordDao`, `ProgrammeDao`, and JUnit 4 DAO tests against Derby Embedded. | Generated `ConnectionProvider`, `PersistedRecord`, `AcademicRecordDao`, `ProgrammeDao`, and `AcademicRecordDaoTest` using `PreparedStatement`, `try-with-resources`, and transaction rollback on batch replace. | Reviewed SQL syntax for Derby 10.14.2.0 (`GENERATED ALWAYS AS IDENTITY`, `BOOLEAN`, `UPPER(...) LIKE ?`), isolated tests to `target/test-db-dao`, and verified 43/43 JUnit 4 tests pass via `mvn clean test`. | `src/main/java/edu/academic/analysis/dao/`, `AcademicRecordDaoTest` |
| 6 | Database implementation | OpenAI Codex | Implement the agreed four tables, settings persistence and saved-plan history. | Implemented startup initialization and both DAOs. Verified setting updates, snapshot retrieval after restarting Java, and persistent deletion using an isolated local Derby database. | Xinyan confirmed the four tables and removed the unused semester note. | DBManager.java, SettingsDao.java, PlanHistoryDao.java |

**Database implementation evidence (entry 6).** After reviewing the four tables, Xinyan confirmed “我们已经确认这四张表的字段了，把semester_note删掉后” and requested the DBManager implementation with “OK你来写吧”. Commit `66ba84f` contains the resulting schema and DAOs. On 2026-11-30, running `mvn clean test` on that commit produced `Tests run: 43, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`. The restart checks above were separate from the 43 Maven tests.

| 7 | Bug fix & verification | Antigravity (Gemini) | Fix JDBC connection leaks in `AcademicRecordDao` and `ProgrammeDao` where `Connection` was not closed after acquiring from `ConnectionProvider`, and add a regression test verifying `isClosed()` is true. | Wrapped all 11 connection-acquiring methods in `try-with-resources` (keeping transaction commit/rollback inside), updated `ConnectionProvider` contract, and added `daoOperationsCloseEveryAcquiredConnection`. | Verified all 13 acquired connections are closed after normal operations and rollback failure (`44/44` JUnit 4 tests passed). | Commit `2f66a4a`, `AcademicRecordDaoTest` |
| 8 | Service & GUI scaffolding | Antigravity (Gemini) | Implement `FileImporterFactory`, `AcademicDataListener`, `RecordProgrammeService`, and initial Swing `MainFrame`, `RecordsPanel`, and `ProgrammePanel` aligned with team interface agreements. | Created service coordination layer, first-run sample seeding with `sample_seeded` flag, and initial Swing panels (`RecordsPanel`, `ProgrammePanel`) without embedding SQL or GPA logic in GUI handlers. | Retained initial crowded `FlowLayout` toolbar in `RecordsPanel` as v1 baseline to capture Before screenshots before Day 3 UI refactoring. | `src/main/java/edu/academic/analysis/service/`, `src/main/java/edu/academic/analysis/ui/` |
| 9 | Service implementation & review | OpenAI Codex (via `codex-dispatch`) + Antigravity (Gemini) | Implement `DiagnosisPlanService`, `PlanningSettings`, `GeneratedPlanBundle`, and JUnit 4 verification tests using the 4 agreed `SYSTEM_SETTINGS` keys and strict `OVERALL`/`MAJOR` routing. | Generated the service layer, DTO records, and 5 JUnit 4 tests (`DiagnosisPlanServiceTest`) covering settings persistence, scope routing, missing-programme errors, and snapshot/TXT immutability. | Code review caught a forward-compatibility bug in Round 1 where a single shared `Connection` was passed via `() -> connection` to both `AcademicRecordDao` and `ProgrammeDao` (which would break after Qihe's try-with-resources DAO fix). Dispatched Round 2 rework so DAOs manage connections via `ConnectionProvider`, added key constants and null guards, and verified `mvn clean test` passed (`48/48`). | `DiagnosisPlanService.java`, `DiagnosisPlanServiceTest.java` |
| 10 | Initial Tab 3/4 GUI & integration | OpenAI Codex (via `codex-dispatch`) + Antigravity (Gemini) | Implement initial AI-generated Swing `WhatIfPanel` (Tab 3) and `RetakePlannerPanel` (Tab 4), integrate both into `Main.java` / `MainFrame`, and wire `AcademicDataListener` on the Swing EDT. | Created `WhatIfPanel`, `RetakePlannerPanel`, and package-private `PanelControls` delegating strictly to `DiagnosisPlanService` (no SQL or GPA formulas in UI), replaced placeholders in `Main.java`, and registered both panels as listeners. | Reviewed full diffs, kept Day 2 manual course-code text entry in `WhatIfPanel` as the initial v1 baseline for Before screenshots prior to Day 3 checkbox-table redesign, verified `mvn clean test` passed (`52/52` after merging Qihe's Day 2 commits), and verified two-JVM restart persistence for settings, saved snapshots, and exported TXT report consistency. | `Main.java`, `WhatIfPanel.java`, `RetakePlannerPanel.java`, `PanelControls.java` |

## Human-designed decisions recorded so far

- The Project 1 topic remains the starting point for Project 2.
- The Project 1 business rules are not changed before lecturer confirmation.
- Project 2 should prioritise GUI, Derby Embedded, DAO, testing and persistence.
- PDF/OCR, external web scraping, future-grade prediction and external LLM integration are not initial priorities.
- A private repository is preferred because the repository contains unpublished course work.

## Future entries required

Add a row for each real use of GenAI during:

- GUI design;
- database schema and DAO design;
- implementation;
- debugging;
- JUnit testing;
- refactoring;
- report and video preparation.

For each row, record what was accepted, rejected or rewritten and why. Sections 1.2 and 2.2 of the Project 2 report must remain student-authored and must not be generated, rewritten or polished by GenAI.
