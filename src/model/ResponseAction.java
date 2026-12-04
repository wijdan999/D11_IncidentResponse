package model;

import exception.InvalidIncidentException;

/** Abstraction: kelas induk semua tindakan penanganan. Tidak bisa dibuat objeknya langsung. */
public abstract class ResponseAction {
    private final String description;

    protected ResponseAction(String description) throws InvalidIncidentException {
        if (description == null || description.isBlank())
            throw new InvalidIncidentException("Deskripsi tindakan wajib diisi");
        this.description = description.trim();
    }

    /** Dibuat berbeda di tiap subkelas (polymorphism). */
    protected abstract int calculateEffectiveness(RiskAssessment risk);

    public abstract String getType();

    /** Method yang sama untuk semua tindakan: hitung efektivitas, turunkan risiko. */
    public final int execute(RiskAssessment risk) {
        int reduction = calculateEffectiveness(risk);
        risk.reduceBy(reduction);
        return reduction;
    }

    public String getDescription() { return description; }

    @Override public String toString() { return getType() + ": " + description; }
}