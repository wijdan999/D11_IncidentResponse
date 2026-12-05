package repository;

import java.util.List;
import java.util.Optional;

// Abstraction: kontrak penyimpanan. Implementasi di memori bisa diganti CSV tanpa mengubah service.
public interface Repository<T> {
    void save(T item);

    Optional<T> findById(String id);

    List<T> findAll();
}
