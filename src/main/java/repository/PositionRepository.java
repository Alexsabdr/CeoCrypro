package repository;

import model.Position;
import model.PositionStatus;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface PositionRepository {

    Position save(Connection connection, Position position);

    Optional<Position> findById(Long id);

    Optional<Position> findByIdForUpdate(Connection connection, Long id);

    void update(Connection connection, Position position);

    List<Position> findAllOpen();

    long countOpen();

    List<Position> findByUserAndStatus(Long userId, PositionStatus status);

    List<Position> findClosedByUser(Long userId, int limit, int offset);

    long countClosedByUser(Long userId);
}
