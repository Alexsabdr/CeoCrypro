package repository;

import model.StoredFile;

import java.util.Optional;

public interface FileRepository {
    void save(StoredFile file);
    Optional<StoredFile> findById(Long id);
    Optional<StoredFile> findByStorageName(String storageName);
    void delete(Long id);
}
