package repository;

import model.StoredFile;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public class FileRepositoryImpl implements FileRepository {



    private static final String SQL_INSERT = "insert into files (owner_id, original_name, storage_name, content_type, size) values (?, ?, ?, ?, ?) returning id, created_at";
    private static final String SQL_SELECT_BY_ID = "select id, owner_id, original_name, storage_name, content_type, size, created_at from files where id = ?";
    private static final String SQL_SELECT_BY_STORAGE_NAME = "select id, owner_id, original_name, storage_name, content_type, size, created_at from files where storage_name = ?";
    private static final String SQL_DELETE = "delete from files where id = ?";

    private final DataSource dataSource;

    public FileRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(StoredFile file) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, file.getOwnerId());
            statement.setString(2, file.getOriginalName());
            statement.setString(3, file.getStorageName());
            statement.setString(4, file.getContentType());
            statement.setLong(5, file.getSize());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    file.setId(resultSet.getLong("id"));
                    file.setCreatedAt(resultSet.getObject("created_at", LocalDateTime.class));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<StoredFile> findById(Long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapFile(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<StoredFile> findByStorageName(String storageName) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_STORAGE_NAME)) {
            statement.setString(1, storageName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapFile(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(Long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_DELETE)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private StoredFile mapFile(ResultSet resultSet) throws SQLException {
        return StoredFile.builder()
                .id(resultSet.getLong("id"))
                .ownerId(resultSet.getLong("owner_id"))
                .originalName(resultSet.getString("original_name"))
                .storageName(resultSet.getString("storage_name"))
                .contentType(resultSet.getString("content_type"))
                .size(resultSet.getLong("size"))
                .createdAt(resultSet.getObject("created_at", LocalDateTime.class))
                .build();
    }
}
