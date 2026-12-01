package edu.academic.analysis.service;

/**
 * Observer interface notified whenever persisted academic records or study
 * programme data changes so GUI tabs can refresh automatically.
 */
@FunctionalInterface
public interface AcademicDataListener {
    void onAcademicDataChanged();
}
