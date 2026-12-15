package service;

import exception.ValidationException;
import model.StoredFile;
import repository.FileRepository;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FileServiceImpl implements FileService {

    private static final Logger LOG = Logger.getLogger(FileServiceImpl.class.getName());

    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_ATTACHMENT_SIZE = 10L * 1024 * 1024;
    private static final int MAX_ORIGINAL_NAME_LENGTH = 255;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );


    private static final Set<String> ALLOWED_ATTACHMENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif",
            "application/pdf",
            "text/plain"
    );

    private static final Map<String, String> MIME_TO_EXTENSION = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif",
            "application/pdf", ".pdf",
            "text/plain", ".txt"
    );

    private final FileRepository fileRepository;
    private final Path storageDir;

    public FileServiceImpl(FileRepository fileRepository, Path storageDir) {
        this.fileRepository = Objects.requireNonNull(fileRepository, "FileRepository не может быть null");
        Objects.requireNonNull(storageDir, "Директория хранения файлов не может быть null");
        this.storageDir = storageDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storageDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось создать директорию для хранения файлов: " + this.storageDir, e);
        }
    }

    @Override
    public StoredFile uploadImage(Long ownerId, String originalName, String contentType, long size, InputStream inputStream) {
        return store(ownerId, originalName, contentType, size, inputStream, ALLOWED_IMAGE_TYPES, MAX_IMAGE_SIZE);
    }

    @Override
    public StoredFile uploadAttachment(Long ownerId, String originalName, String contentType, long size, InputStream inputStream) {
        return store(ownerId, originalName, contentType, size, inputStream, ALLOWED_ATTACHMENT_TYPES, MAX_ATTACHMENT_SIZE);
    }

    @Override
    public Optional<StoredFile> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return fileRepository.findById(id);
    }

    @Override
    public Optional<StoredFile> findByStorageName(String storageName) {
        if (storageName == null || storageName.isBlank()) {
            return Optional.empty();
        }
        return fileRepository.findByStorageName(storageName);
    }

    @Override
    public Path getFilePath(StoredFile file) {
        if (file == null || file.getStorageName() == null || file.getStorageName().isBlank()) {
            throw new ValidationException("Файл не найден");
        }
        return resolveSafePath(file.getStorageName());
    }

    @Override
    public void delete(Long id, Long requesterId, boolean isAdmin) {
        if (id == null) {
            throw new ValidationException("Файл не найден");
        }
        StoredFile file = fileRepository.findById(id)
                .filter(f -> isAdmin || (requesterId != null && requesterId.equals(f.getOwnerId())))
                .orElseThrow(() -> new ValidationException("Файл не найден"));
        removeStoredFile(file);
    }

    @Override
    public void deleteInternal(Long id) {
        if (id == null) {
            return;
        }
        fileRepository.findById(id).ifPresent(this::removeStoredFile);
    }

    private void removeStoredFile(StoredFile file) {
        fileRepository.delete(file.getId());
        deleteQuietly(resolveSafePath(file.getStorageName()));
    }

    private StoredFile store(
            Long ownerId,
            String originalName,
            String contentType,
            long size,
            InputStream inputStream,
            Set<String> allowedTypes,
            long maxSize) {
        if (ownerId == null) {
            throw new ValidationException("Пользователь не определён");
        }
        if (inputStream == null || size <= 0) {
            throw new ValidationException("Файл пустой или не передан");
        }
        if (size > maxSize) {
            throw new ValidationException("Размер файла превышает допустимый лимит (" + (maxSize / (1024 * 1024)) + " МБ)");
        }

        String normalizedType = normalizeContentType(contentType);
        if (!allowedTypes.contains(normalizedType)) {
            throw new ValidationException("Неподдерживаемый формат файла: " + normalizedType);
        }

        byte[] data = readBounded(inputStream, maxSize);
        validateSignature(data, normalizedType);

        String safeOriginalName = sanitizeOriginalName(originalName, normalizedType);
        String storageName = UUID.randomUUID() + MIME_TO_EXTENSION.get(normalizedType);
        Path targetPath = resolveSafePath(storageName);

        try {
            Files.write(targetPath, data, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            throw new UncheckedIOException("Файл с таким именем уже существует: " + storageName, e);
        } catch (IOException e) {
            deleteQuietly(targetPath);
            throw new UncheckedIOException("Ошибка сохранения файла на диск", e);
        }

        StoredFile file = StoredFile.builder()
                .ownerId(ownerId)
                .originalName(safeOriginalName)
                .storageName(storageName)
                .contentType(normalizedType)
                .size(data.length)
                .build();

        try {
            fileRepository.save(file);
            return file;
        } catch (RuntimeException e) {
            deleteQuietly(targetPath);
            throw e;
        }
    }

    private Path resolveSafePath(String storageName) {
        Path resolved = storageDir.resolve(storageName).normalize();
        if (!resolved.startsWith(storageDir)) {
            throw new ValidationException("Некорректное имя файла");
        }
        return resolved;
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Не удалось удалить файл с диска: " + path, e);
        }
    }

    private byte[] readBounded(InputStream inputStream, long maxSize) {
        try (InputStream in = inputStream) {
            int limit = (int) maxSize;
            byte[] data = in.readNBytes(limit + 1);
            if (data.length == 0) {
                throw new ValidationException("Файл пустой");
            }
            if (data.length > limit) {
                throw new ValidationException("Размер файла превышает допустимый лимит (" + (maxSize / (1024 * 1024)) + " МБ)");
            }
            return data;
        } catch (IOException e) {
            throw new ValidationException("Не удалось прочитать загруженный файл");
        }
    }

    private void validateSignature(byte[] data, String contentType) {
        boolean valid = switch (contentType) {
            case "image/jpeg" -> data.length >= 3
                    && (data[0] & 0xFF) == 0xFF
                    && (data[1] & 0xFF) == 0xD8
                    && (data[2] & 0xFF) == 0xFF;
            case "image/png" -> data.length >= 8
                    && (data[0] & 0xFF) == 0x89
                    && data[1] == 0x50
                    && data[2] == 0x4E
                    && data[3] == 0x47
                    && data[4] == 0x0D
                    && data[5] == 0x0A
                    && data[6] == 0x1A
                    && data[7] == 0x0A;
            case "image/gif" -> data.length >= 4
                    && headerMatches(data, "GIF8");
            case "image/webp" -> data.length >= 12
                    && headerMatches(data, "RIFF")
                    && data[8] == 'W'
                    && data[9] == 'E'
                    && data[10] == 'B'
                    && data[11] == 'P';
            case "application/pdf" -> data.length >= 5
                    && headerMatches(data, "%PDF-");
            case "text/plain" -> isValidText(data);
            default -> false;
        };

        if (!valid) {
            throw new ValidationException("Содержимое файла не соответствует заявленному типу " + contentType);
        }
    }

    private boolean headerMatches(byte[] data, String prefix) {
        for (int i = 0; i < prefix.length(); i++) {
            if (data[i] != (byte) prefix.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidText(byte[] data) {
        int checkLength = Math.min(data.length, 512);
        for (int i = 0; i < checkLength; i++) {
            if (data[i] == 0) {
                return false;
            }
        }
        return true;
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new ValidationException("Не указан тип файла");
        }
        int semicolon = contentType.indexOf(';');
        String base = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private String sanitizeOriginalName(String originalName, String contentType) {
        String defaultName = "file" + MIME_TO_EXTENSION.getOrDefault(contentType, "");
        if (originalName == null || originalName.isBlank()) {
            return defaultName;
        }
        String name = originalName.replace('\\', '/');
        int lastSlash = name.lastIndexOf('/');
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty()) {
            return defaultName;
        }
        if (name.length() > MAX_ORIGINAL_NAME_LENGTH) {
            name = name.substring(0, MAX_ORIGINAL_NAME_LENGTH);
        }
        return name;
    }
}