package repository;

import model.User;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(Long id);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    void save(Connection connection, User user);
    void updateLastLogin(Long id);
    long count();
    List<User> findAll(int limit, int offset);
    void setBlocked(Long id, boolean blocked);
    void updateProfile(Long id, String firstName, String lastName);
    void updatePassword(Long id, String passwordHash);
    void updateAvatar(Long id, Long fileId);

}
