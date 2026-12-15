package repository;

import model.Transfer;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface TransferRepository {

    Transfer save(Connection connection, Transfer transfer);

    Optional<String> findAddress(Long userId);

    Optional<Long> findUserIdByAddress(String address);

    List<Transfer> findByAddress(String address, int limit);

    List<Transfer> findPending(int limit);

    long countPending();

    List<Transfer> findPendingForUpdate(Connection connection);

    List<Transfer> findByBlockId(Connection connection, Long blockId);

    List<Transfer> findWithCoinByBlockId(Long blockId);

    void bindToBlock(Connection connection, Long blockId, List<Long> transferIds);
}
