package repository;

import exception.BusinessRuleException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Collection: Map menjaga akses cepat per ID dan urutan penyimpanan tetap terjaga
public abstract class MemoryRepository<T> implements Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();
    private Runnable onChange;

    protected abstract String idOf(T item);

    protected abstract String label();

    @Override
    public void save(T item) {
        items.put(idOf(item), item);
        if (onChange != null) onChange.run();
    }

    // Dipakai penyimpanan otomatis: dipanggil setiap kali ada data yang disimpan ke repository
    public void setOnChange(Runnable onChange) { this.onChange = onChange; }

    public void clear() { items.clear(); }

    @Override
    public Optional<T> findById(String id) { return Optional.ofNullable(items.get(id)); }

    @Override
    public List<T> findAll() { return new ArrayList<>(items.values()); }

    public T requireById(String id) throws BusinessRuleException {
        return findById(id).orElseThrow(() -> new BusinessRuleException("VALIDASI", label() + " dengan ID " + id + " tidak ditemukan"));
    }

    protected int count() { return items.size(); }
}
