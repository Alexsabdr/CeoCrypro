package service;

import dto.WatchlistResponse;
import exception.ValidationException;
import model.Coin;
import repository.CoinRepository;
import repository.WatchlistRepository;

import java.util.Set;

public class WatchlistServiceImpl implements WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final CoinRepository coinRepository;

    public WatchlistServiceImpl(WatchlistRepository watchlistRepository, CoinRepository coinRepository) {
        this.watchlistRepository = watchlistRepository;
        this.coinRepository = coinRepository;
    }

    @Override
    public WatchlistResponse toggle(Long userId, Long coinId) {
        if (coinId == null) {
            throw new ValidationException("Выберите монету");
        }
        Coin coin = coinRepository.findById(coinId)
                .orElseThrow(() -> new ValidationException("Монета не найдена"));

        if (watchlistRepository.exists(userId, coinId)) {
            watchlistRepository.remove(userId, coinId);
            return new WatchlistResponse(coinId, false);
        }

        if (!coin.isActive()) {
            throw new ValidationException("Монета сейчас недоступна");
        }
        if ("USDT".equalsIgnoreCase(coin.getSymbol())) {
            throw new ValidationException("USDT нельзя добавить в избранное");
        }
        watchlistRepository.add(userId, coinId);
        return new WatchlistResponse(coinId, true);
    }

    @Override
    public Set<Long> getCoinIds(Long userId) {
        return watchlistRepository.findCoinIds(userId);
    }
}
