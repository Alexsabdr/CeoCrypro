package service;

import model.StoredFile;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Optional;

public interface FileService {

    StoredFile uploadImage(Long ownerId, String originalName, String contentType, long size, InputStream inputStream);

    StoredFile uploadAttachment(Long ownerId, String originalName, String contentType, long size, InputStream inputStream);

    Optional<StoredFile> findById(Long id);

    Optional<StoredFile> findByStorageName(String storageName);

    Path getFilePath(StoredFile file);

    void delete(Long id, Long requesterId, boolean isAdmin);

    void deleteInternal(Long id);
}