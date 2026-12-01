package edu.academic.analysis.dao;

import edu.academic.analysis.ProgrammeCourse;
import edu.academic.analysis.StudyProgramme;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Data Access Object for the {@code PROGRAMME_COURSES} table in Apache Derby.
 */
public final class ProgrammeDao {
    private static final String INSERT_SQL =
            "INSERT INTO PROGRAMME_COURSES (COURSE_CODE, COURSE_NAME, CREDITS, CATEGORY, IS_RELEVANT) "
                    + "VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_ALL_SQL =
            "SELECT COURSE_CODE, COURSE_NAME, CREDITS, CATEGORY, IS_RELEVANT "
                    + "FROM PROGRAMME_COURSES ORDER BY COURSE_CODE";
    private static final String UPDATE_RELEVANCE_SQL =
            "UPDATE PROGRAMME_COURSES SET IS_RELEVANT = ? WHERE COURSE_CODE = ?";
    private static final String DELETE_ALL_SQL =
            "DELETE FROM PROGRAMME_COURSES";

    private final ConnectionProvider connectionProvider;

    public ProgrammeDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider, "connectionProvider must not be null");
    }

    public void replaceAll(StudyProgramme programme) throws SQLException {
        Objects.requireNonNull(programme, "programme must not be null");
        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement deletePs = conn.prepareStatement(DELETE_ALL_SQL)) {
                    deletePs.executeUpdate();
                }
                try (PreparedStatement insertPs = conn.prepareStatement(INSERT_SQL)) {
                    for (ProgrammeCourse course : programme.getCourses()) {
                        insertPs.setString(1, course.getCourseCode());
                        insertPs.setString(2, course.getCourseName());
                        insertPs.setDouble(3, course.getCredits());
                        insertPs.setString(4, course.getCategory());
                        insertPs.setBoolean(5, course.isRelevant());
                        insertPs.addBatch();
                    }
                    insertPs.executeBatch();
                }
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public List<ProgrammeCourse> findAll() throws SQLException {
        List<ProgrammeCourse> courses = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(SELECT_ALL_SQL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                courses.add(new ProgrammeCourse(
                        rs.getString("COURSE_CODE"),
                        rs.getString("COURSE_NAME"),
                        rs.getDouble("CREDITS"),
                        rs.getString("CATEGORY"),
                        rs.getBoolean("IS_RELEVANT")));
            }
        }
        return courses;
    }

    public StudyProgramme loadStudyProgramme() throws SQLException {
        List<ProgrammeCourse> courses = findAll();
        return courses.isEmpty() ? null : new StudyProgramme(courses);
    }

    public boolean updateRelevance(String courseCode, boolean relevant) throws SQLException {
        Objects.requireNonNull(courseCode, "courseCode must not be null");
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(UPDATE_RELEVANCE_SQL)) {
            ps.setBoolean(1, relevant);
            ps.setString(2, courseCode.trim().toUpperCase(Locale.ROOT));
            return ps.executeUpdate() > 0;
        }
    }

    public void deleteAll() throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(DELETE_ALL_SQL)) {
            ps.executeUpdate();
        }
    }
}
