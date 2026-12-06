package gui;

public enum Role {
    REPORTER("Pelapor / SIEM", "Melaporkan atau membangkitkan insiden"),
    MANAGER("SOC Manager", "Triase antrean dan menugaskan analis"),
    ANALYST("Security Analyst", "Menangani insiden yang ditugaskan"),
    AUDITOR("Auditor / Admin", "Kelola kategori dan tinjau riwayat");

    private final String label;
    private final String description;

    Role(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() { return label; }
    public String getDescription() { return description; }
}
