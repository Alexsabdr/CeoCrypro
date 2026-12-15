package repository;

import exception.DatabaseException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RecoveryWordRepositoryImpl implements RecoveryWordRepository {

    private static final String SQL_SELECT_ALL = "select word from recovery_words order by id asc";
    private static final String SQL_SELECT_RANDOM = "select word from recovery_words order by random() limit ?";
    private static final String SQL_COUNT = "select count(*) from recovery_words";

    private final DataSource dataSource;

    public RecoveryWordRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<String> findAllWords() {
        List<String> words = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_ALL);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                words.add(rs.getString("word"));
            }
            return words;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки словаря кодовых слов", e);
        }
    }

    @Override
    public List<String> findRandomWords(int count) {
        List<String> words = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_RANDOM)) {
            statement.setInt(1, count);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    words.add(rs.getString("word"));
                }
            }
            return words;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка генерации кодовой фразы", e);
        }
    }

    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта слов в словаре", e);
        }
    }
}