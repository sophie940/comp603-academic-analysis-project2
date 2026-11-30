package edu.academic.analysis.dao;

import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Saves snapshots independently of later edits to courses and rules. */
public final class PlanHistoryDao {
    public record Snapshot(String scope, Double baselineGpa, double targetGpa,
                           Double projectedGpa, String status, String selectedCourses) {}
    public record SavedPlan(int id, LocalDateTime createdAt, Snapshot snapshot) {}

    private final ConnectionProvider database;

    public PlanHistoryDao(ConnectionProvider database) {
        this.database = database;
    }

    public int save(Snapshot plan) throws SQLException {
        String sql = """
                INSERT INTO saved_plans
                (scope, baseline_gpa, target_gpa, projected_gpa, status, selected_courses)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (var connection = database.getConnection();
             var insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, plan.scope());
            insert.setObject(2, plan.baselineGpa(), Types.DOUBLE);
            insert.setDouble(3, plan.targetGpa());
            insert.setObject(4, plan.projectedGpa(), Types.DOUBLE);
            insert.setString(5, plan.status());
            insert.setString(6, plan.selectedCourses());
            insert.executeUpdate();
            try (var keys = insert.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Missing generated plan ID");
                return keys.getInt(1);
            }
        }
    }

    public List<SavedPlan> findAll() throws SQLException {
        String sql = """
                SELECT plan_id, created_at, scope, baseline_gpa, target_gpa,
                       projected_gpa, status, selected_courses
                FROM saved_plans ORDER BY created_at DESC, plan_id DESC
                """;
        var plans = new ArrayList<SavedPlan>();
        try (var connection = database.getConnection();
             var query = connection.prepareStatement(sql);
             var rows = query.executeQuery()) {
            while (rows.next()) {
                var snapshot = new Snapshot(rows.getString("scope"),
                        (Double) rows.getObject("baseline_gpa"), rows.getDouble("target_gpa"),
                        (Double) rows.getObject("projected_gpa"), rows.getString("status"),
                        rows.getString("selected_courses"));
                plans.add(new SavedPlan(rows.getInt("plan_id"),
                        rows.getTimestamp("created_at").toLocalDateTime(), snapshot));
            }
        }
        return plans;
    }

    public boolean delete(int id) throws SQLException {
        try (var connection = database.getConnection();
             var statement = connection.prepareStatement("DELETE FROM saved_plans WHERE plan_id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }
}
