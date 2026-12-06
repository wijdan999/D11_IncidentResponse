package gui;

import model.SecurityAnalyst;

// Keadaan yang dibagi antarlayar: siapa yang login dan insiden mana yang sedang dipilih
public class Session {
    private Role role;
    private SecurityAnalyst analyst;
    private String selectedIncidentId;

    public void start(Role role, SecurityAnalyst analyst) {
        this.role = role;
        this.analyst = analyst;
        this.selectedIncidentId = null;
    }

    public Role getRole() { return role; }
    public SecurityAnalyst getAnalyst() { return analyst; }
    public String getSelectedIncidentId() { return selectedIncidentId; }
    public void setSelectedIncidentId(String id) { this.selectedIncidentId = id; }

    public String roleDisplay() {
        return role == Role.ANALYST && analyst != null ? role.getLabel() + " - " + analyst.getName() : role.getLabel();
    }
}
