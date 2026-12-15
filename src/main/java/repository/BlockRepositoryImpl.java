package repository;

import dto.BlockDto;
import exception.DatabaseException;
import model.Block;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

public class BlockRepositoryImpl implements BlockRepository {

    private static final String SQL_INSERT = "insert into blocks (prev_hash, hash, nonce, created_at) values (?, ?, ?, ?) returning id";
    private static final String SQL_SELECT_LAST_FOR_UPDATE = "select id, prev_hash, hash, nonce, created_at from blocks order by id desc limit 1 for update";
    private static final String SQL_SELECT_BY_ID = "select id, prev_hash, hash, nonce, created_at from blocks where id = ?";
    private static final String SQL_SELECT_BY_HASH = "select id, prev_hash, hash, nonce, created_at from blocks where hash = ?";
    private static final String SQL_SELECT_ALL_DESC =
            "select b.id, b.prev_hash, b.hash, b.nonce, b.created_at, count(t.id) as transfers_count " +
                    "from blocks b left join transfers t on t.block_id = b.id " +
                    "group by b.id, b.prev_hash, b.hash, b.nonce, b.created_at " +
                    "order by b.id desc limit ? offset ?";
    private static final String SQL_SELECT_ALL_ASC = "select id, prev_hash, hash, nonce, created_at from blocks order by id asc";
    private static final String SQL_COUNT = "select count(*) from blocks";

    private final DataSource dataSource;

    public BlockRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Block save(Connection connection, Block block) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setString(1, block.getPrevHash());
            statement.setString(2, block.getHash());
            statement.setLong(3, block.getNonce());
            statement.setLong(4, block.getCreatedAt());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    block.setId(rs.getLong("id"));
                }
                return block;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения блока", e);
        }
    }

    @Override
    public Optional<Block> findLastForUpdate(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_SELECT_LAST_FOR_UPDATE);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? Optional.of(mapBlock(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения последнего блока", e);
        }
    }

    @Override
    public Optional<Block> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapBlock(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка поиска блока", e);
        }
    }

    @Override
    public Optional<Block> findByHash(String hash) {
        if (hash == null || hash.isBlank()) {
            return Optional.empty();
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_HASH)) {
            statement.setString(1, hash.trim());
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapBlock(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка поиска блока по хешу", e);
        }
    }

    @Override
    public List<BlockDto> findAll(int limit, int offset) {
        List<BlockDto> blocks = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_ALL_DESC)) {
            statement.setInt(1, limit);
            statement.setInt(2, offset);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    blocks.add(BlockDto.builder()
                            .id(rs.getLong("id"))
                            .prevHash(rs.getString("prev_hash").trim())
                            .hash(rs.getString("hash").trim())
                            .nonce(rs.getLong("nonce"))
                            .createdAt(new Date(rs.getLong("created_at")))
                            .transfersCount(rs.getInt("transfers_count"))
                            .build());
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения списка блоков", e);
        }
        return blocks;
    }

    @Override
    public List<Block> findAllAsc(Connection connection) {
        List<Block> blocks = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_SELECT_ALL_ASC);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                blocks.add(mapBlock(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки цепи блоков", e);
        }
        return blocks;
    }

    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта блоков", e);
        }
    }

    private Block mapBlock(ResultSet rs) throws SQLException {
        return Block.builder()
                .id(rs.getLong("id"))
                .prevHash(rs.getString("prev_hash").trim())
                .hash(rs.getString("hash").trim())
                .nonce(rs.getLong("nonce"))
                .createdAt(rs.getLong("created_at"))
                .build();
    }
}
