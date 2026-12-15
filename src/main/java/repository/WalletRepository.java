package repository;

import model.Wallet;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.*;

public interface WalletRepository {
    List<Wallet> findByUser(Long userId);
    Optional<Wallet> find(Long userId, Long coinId);
    Optional<Wallet> findForUpdate(Connection connection, Long userId, Long coinId);
    void upsert(Connection connection, Long userId, Long coinId, BigDecimal amount);
}
