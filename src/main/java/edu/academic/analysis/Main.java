package edu.academic.analysis;

/**
 * Application entry point.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws java.sql.SQLException {
        edu.academic.analysis.dao.DBManager.getInstance().initialize();
        new AcademicAnalysisCUI().run();
    }
}
