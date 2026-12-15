package service;

import model.Trade;
import model.TradeSide;

import java.util.List;

public interface TradeService {

    Trade executeTrade(Long userId, Long coinId, TradeSide side, String rawAmount);

    List<Trade> getUserTrades(Long userId, int page, int pageSize);

    long countUserTrades(Long userId);

    long countAllTrades();
}