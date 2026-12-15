package repository;

import dto.BlockDto;
import model.Block;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface BlockRepository {

    Block save(Connection connection, Block block);

    Optional<Block> findLastForUpdate(Connection connection);

    Optional<Block> findById(Long id);

    Optional<Block> findByHash(String hash);

    List<BlockDto> findAll(int limit, int offset);

    List<Block> findAllAsc(Connection connection);

    long count();
}
