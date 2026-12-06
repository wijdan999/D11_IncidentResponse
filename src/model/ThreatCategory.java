package model;

import exception.BusinessRuleException;

public class ThreatCategory {
    public static final double MIN_WEIGHT = 0.5;
    public static final double MAX_WEIGHT = 2.0;

    private final String categoryId;
    private String name;
    private String description;
    private double baseWeight;

    public ThreatCategory(String categoryId, String name, String description, double baseWeight)
            throws BusinessRuleException {
        if (categoryId == null || categoryId.isBlank()) throw new BusinessRuleException("VALIDASI", "ID kategori wajib diisi");
        if (name == null || name.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama kategori wajib diisi");
        this.categoryId = categoryId.trim();
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        setBaseWeight(baseWeight);
    }

    public void setBaseWeight(double baseWeight) throws BusinessRuleException {
        if (baseWeight < MIN_WEIGHT || baseWeight > MAX_WEIGHT) {
            throw new BusinessRuleException("BR-01", "Bobot kategori harus antara " + MIN_WEIGHT + " dan " + MAX_WEIGHT);
        }
        this.baseWeight = baseWeight;
    }

    // KF-02: Auditor/Admin mengubah data kategori; semua nilai divalidasi dulu supaya objek tidak berubah setengah jalan
    public void update(String name, String description, double baseWeight) throws BusinessRuleException {
        if (name == null || name.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama kategori wajib diisi");
        setBaseWeight(baseWeight);
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
    }

    public String getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getBaseWeight() { return baseWeight; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ThreatCategory && ((ThreatCategory) o).categoryId.equals(categoryId);
    }

    @Override
    public int hashCode() { return categoryId.hashCode(); }

    @Override
    public String toString() { return name; }
}