package model;

public class ThreatCategory {
    private final String name;
    private final int baseWeight; // bobot risiko dasar, 0-3

    public ThreatCategory(String name, int baseWeight) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama kategori kosong");
        if (baseWeight < 0 || baseWeight > 3) throw new IllegalArgumentException("Bobot harus 0-3");
        this.name = name;
        this.baseWeight = baseWeight;
    }

    public String getName() { return name; }
    public int getBaseWeight() { return baseWeight; }
    @Override public String toString() { return name; }
}