package service;

import dto.WatchlistResponse;

import java.util.Set;

public interface WatchlistService {
    WatchlistResponse toggle(Long userId, Long coinId);
    Set<Long> getCoinIds(Long userId);
}
