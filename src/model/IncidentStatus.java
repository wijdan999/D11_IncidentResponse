package model;

public enum IncidentStatus {
    REPORTED, TRIAGED, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED;

    // BR-04: hanya boleh maju satu langkah
    public boolean canTransitionTo(IncidentStatus next) {
        return next != null && next.ordinal() == ordinal() + 1;
    }
}