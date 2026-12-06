package service;

import exception.BusinessRuleException;
import java.util.List;
import model.ThreatCategory;
import repository.CategoryRepository;

// KF-02: pengelolaan master kategori ancaman oleh Auditor/Admin
public class CategoryService {
    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) { this.categories = categories; }

    public List<ThreatCategory> getAll() { return categories.findAll(); }

    public ThreatCategory createCategory(String name, String description, double baseWeight) throws BusinessRuleException {
        ensureNameFree(name, null);
        ThreatCategory category = new ThreatCategory(categories.nextId(), name, description, baseWeight);
        categories.save(category);
        return category;
    }

    public ThreatCategory updateCategory(String categoryId, String name, String description, double baseWeight) throws BusinessRuleException {
        ThreatCategory category = categories.requireById(categoryId);
        ensureNameFree(name, category);
        category.update(name, description, baseWeight);
        categories.save(category);
        return category;
    }

    private void ensureNameFree(String name, ThreatCategory self) throws BusinessRuleException {
        if (name == null || name.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama kategori wajib diisi");
        if (categories.findByName(name.trim()).filter(c -> c != self).isPresent()) {
            throw new BusinessRuleException("VALIDASI", "Kategori dengan nama \"" + name.trim() + "\" sudah ada");
        }
    }
}
