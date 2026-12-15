package repository;

import java.util.Set;

public interface WatchlistRepository {
    void add(Long userId, Long coinId);
    void remove(Long userId, Long coinId);
    boolean exists(Long userId, Long coinId);
    Set<Long> findCoinIds(Long userId);
}
