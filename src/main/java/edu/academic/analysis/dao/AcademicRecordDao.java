package edu.academic.analysis.dao;

import edu.academic.analysis.AcademicRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Data Access Object for the {@code ACADEMIC_RECORDS} table in Apache Derby.
 */
public final class AcademicRecordDao {
    private static final String INSERT_SQL =
            "INSERT INTO ACADEMIC_RECORDS (COURSE_CODE, COURSE_NAME, CREDITS, GRADE) "
                    + "VALUES (?, ?, ?, ?)";
    private static final String SELECT_ALL_SQL =
            "SELECT RECORD_ID, COURSE_CODE, COURSE_NAME, CREDITS, GRADE "
                    + "FROM ACADEMIC_RECORDS ORDER BY RECORD_ID";
    private static final String UPDATE_SQL =
            "UPDATE ACADEMIC_RECORDS SET COURSE_CODE = ?, COURSE_NAME = ?, CREDITS = ?, GRADE = ? "
                    + "WHERE RECORD_ID = ?";
    private static final String DELETE_BY_ID_SQL =
            "DELETE FROM ACADEMIC_RECORDS WHERE RECORD_ID = ?";
    private static final String DELETE_ALL_SQL =
            "DELETE FROM ACADEMIC_RECORDS";

    private final ConnectionProvider connectionProvider;

    public AcademicRecordDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider, "connectionProvider must not be null");
    }

    public int insert(AcademicRecord record) throws SQLException {
        Objects.requireNonNull(record, "record must not be null");
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            bindRecord(ps, record);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Failed to retrieve generated RECORD_ID");
            }
        }
    }

    public void replaceAll(Collection<AcademicRecord> records) throws SQLException {
        Objects.requireNonNull(records, "records must not be null");
        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement deletePs = conn.prepareStatement(DELETE_ALL_SQL)) {
                    deletePs.executeUpdate();
                }
                try (PreparedStatement insertPs = conn.prepareStatement(INSERT_SQL)) {
                    for (AcademicRecord record : records) {
                        Objects.requireNonNull(record, "records must not contain null");
                        bindRecord(insertPs, record);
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

    public List<PersistedRecord> findAll() throws SQLException {
        List<PersistedRecord> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(SELECT_ALL_SQL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        }
        return results;
    }

    public List<PersistedRecord> findByFilter(
            String keyword, boolean failedOnly, double passGrade) throws SQLException {
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toUpperCase(Locale.ROOT);
        boolean hasKeyword = !normalizedKeyword.isEmpty();

        StringBuilder sql = new StringBuilder(
                "SELECT RECORD_ID, COURSE_CODE, COURSE_NAME, CREDITS, GRADE FROM ACADEMIC_RECORDS WHERE 1=1");
        if (hasKeyword) {
            sql.append(" AND (UPPER(COURSE_CODE) LIKE ? OR UPPER(COURSE_NAME) LIKE ?)");
        }
        if (failedOnly) {
            sql.append(" AND GRADE < ?");
        }
        sql.append(" ORDER BY RECORD_ID");

        List<PersistedRecord> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIndex = 1;
            if (hasKeyword) {
                String pattern = "%" + normalizedKeyword + "%";
                ps.setString(paramIndex++, pattern);
                ps.setString(paramIndex++, pattern);
            }
            if (failedOnly) {
                ps.setDouble(paramIndex, passGrade);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    public boolean update(int recordId, AcademicRecord updated) throws SQLException {
        Objects.requireNonNull(updated, "updated record must not be null");
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(UPDATE_SQL)) {
            bindRecord(ps, updated);
            ps.setInt(5, recordId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteById(int recordId) throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(DELETE_BY_ID_SQL)) {
            ps.setInt(1, recordId);
            return ps.executeUpdate() > 0;
        }
    }

    public void deleteAll() throws SQLException {
        try (Connection conn = connectionProvider.getConnection();
                PreparedStatement ps = conn.prepareStatement(DELETE_ALL_SQL)) {
            ps.executeUpdate();
        }
    }

    private void bindRecord(PreparedStatement ps, AcademicRecord record) throws SQLException {
        ps.setString(1, record.getCourseCode());
        ps.setString(2, record.getCourseName());
        ps.setDouble(3, record.getCredits());
        ps.setDouble(4, record.getGrade());
    }

    private PersistedRecord mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("RECORD_ID");
        AcademicRecord record = new AcademicRecord(
                rs.getString("COURSE_CODE"),
                rs.getString("COURSE_NAME"),
                rs.getDouble("CREDITS"),
                rs.getDouble("GRADE"));
        return new PersistedRecord(id, record);
    }
}
