package service;

import dto.CoinForm;
import model.Coin;

import java.util.List;

public interface CoinService {
    List<Coin> findActive();
    Coin findById(Long id);
    List<Coin> findAll();
    void create(CoinForm form);
    void update(CoinForm form);
    void delete(Long id);
    void updateIcon(Long coinId, Long fileId);
    void simulateMarket();
}
