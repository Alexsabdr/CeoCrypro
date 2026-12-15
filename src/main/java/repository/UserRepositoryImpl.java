package repository;

import model.Role;
import model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepositoryImpl implements UserRepository {


    private static final String SQL_UPDATE_LAST_LOGIN_AT = "update users set last_login_at = now() where id = ?";
    private static final String SQL_INSERT = "insert into users (first_name, last_name, email, username, password_hash, recovery_hash, role) values (?, ?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_SELECT_BY_ID = "select id, first_name, last_name, email , username, password_hash, recovery_hash, role, avatar_file_id, blocked, created_at, last_login_at from users where id = ?";
    private static final String SQL_SELECT_BY_EMAIL = "select id, first_name, last_name, email , username, password_hash, recovery_hash, role, avatar_file_id, blocked, created_at, last_login_at from users where email = ?";
    private static final String SQL_EXISTS_BY_EMAIL = "select exists (select 1 from users where email = ?)";
    private static final String SQL_EXISTS_BY_USERNAME = "select exists (select 1 from users where username = ?)";
    private static final String SQL_COUNT = "select count(*) from users";
    private static final String SQL_SELECT_ALL = "select id, first_name, last_name, email , username, password_hash, recovery_hash, role, avatar_file_id, blocked, created_at, last_login_at from users order by id limit ? offset ?";
    private static final String SQL_UPDATE_BLOCKED = "update users set blocked = ? where id = ?";
    private static final String SQL_UPDATE_PROFILE = "update users set first_name = ?, last_name = ? where id = ?";
    private static final String SQL_UPDATE_PASSWORD = "update users set password_hash = ? where id = ?";
    private static final String SQL_UPDATE_AVATAR = "update users set avatar_file_id = ? where id = ?";

    private final DataSource dataSource;

    public UserRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<User> findById(Long id) {
        if(id == null) return Optional.empty();
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ID)){
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapUsers(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) return Optional.empty();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_EMAIL)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapUsers(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean existsByEmail(String email) {
        if(email == null) return false;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_BY_EMAIL)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

        @Override
    public boolean existsByUsername(String username) {
            if(username == null) return false;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_BY_USERNAME)){
            statement.setString(1,username);
            try(ResultSet resultSet = statement.executeQuery()){
                resultSet.next();
                return resultSet.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void save(Connection connection, User user) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setString(1, user.getFirstName());
            statement.setString(2, user.getLastName());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getUsername());
            statement.setString(5, user.getPasswordHash());
            statement.setString(6, user.getRecoveryHash());
            statement.setString(7, user.getRole().name());
            try (ResultSet resultset = statement.executeQuery()) {
                if (resultset.next()) {
                    user.setId(resultset.getLong("id"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updateLastLogin(Long id) {
        if(id == null) return;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_LAST_LOGIN_AT)){
            statement.setLong(1,id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }


    }

    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<User> findAll(int limit, int offset) {
        List<User> users = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_ALL)) {
            statement.setInt(1, limit);
            statement.setInt(2, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    users.add(mapUsers(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return users;
    }

    @Override
    public void setBlocked(Long id, boolean blocked) {
        if(id == null) return;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_BLOCKED)){
            statement.setBoolean(1, blocked);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updateProfile(Long id, String firstName, String lastName) {
        if(id == null) return;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_PROFILE)){
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setLong(3, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updatePassword(Long id, String passwordHash) {
        if(id == null) return;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_PASSWORD)){
            statement.setString(1, passwordHash);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updateAvatar(Long id, Long fileId) {
        if(id == null || fileId == null) return;
        try(Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_AVATAR)){
            statement.setLong(1, fileId);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private User mapUsers(ResultSet resultSet) throws SQLException{
        return  User.builder()
                .id(resultSet.getLong("id"))
                .firstName(resultSet.getString("first_name"))
                .lastName(resultSet.getString("last_name"))
                .email(resultSet.getString("email"))
                .username(resultSet.getString("username"))
                .passwordHash(resultSet.getString("password_hash"))
                .recoveryHash(resultSet.getString("recovery_hash"))
                .role(Role.valueOf(resultSet.getString("role")))
                .avatarFileId(resultSet.getObject("avatar_file_id", Long.class))
                .blocked(resultSet.getBoolean("blocked"))
                .createdAt(resultSet.getObject("created_at", LocalDateTime.class))
                .lastLoginAt(resultSet.getObject("last_login_at", LocalDateTime.class))
                .build();
    }
}
