package service;

import exception.ValidationException;
import model.Coin;
import model.Trade;
import model.TradeSide;
import model.Wallet;
import repository.CoinRepository;
import repository.TradeRepository;
import repository.WalletRepository;
import util.TransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.List;

public class TradeServiceImpl implements TradeService {

    private static final int MAX_AMOUNT_SCALE = 8;
    private static final String QUOTE_SYMBOL = "USDT";

    private final TransactionManager transactionManager;
    private final TradeRepository tradeRepository;
    private final CoinRepository coinRepository;
    private final WalletRepository walletRepository;

    public TradeServiceImpl(TransactionManager transactionManager, TradeRepository tradeRepository, CoinRepository coinRepository, WalletRepository walletRepository) {
        this.transactionManager = transactionManager;
        this.tradeRepository = tradeRepository;
        this.coinRepository = coinRepository;
        this.walletRepository = walletRepository;
    }

    @Override
    public Trade executeTrade(Long userId, Long coinId, TradeSide side, String rawAmount) {
        if (userId == null || coinId == null || side == null) {
            throw new ValidationException("Заполните все поля");
        }

        BigDecimal amount = parseAmount(rawAmount);

        Coin coin = coinRepository.findById(coinId).orElse(null);

        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }
        if (!coin.isActive()) {
            throw new ValidationException("Монета отключена");
        }
        if (QUOTE_SYMBOL.equalsIgnoreCase(coin.getSymbol())) {
            throw new ValidationException("Нельзя торговать USDT к самому себе");
        }

        Coin usdt = coinRepository.findBySymbol(QUOTE_SYMBOL).orElse(null);
        if (usdt == null) {
            throw new IllegalStateException("В базе нет монеты USDT");
        }

        BigDecimal price = coin.getPrice();
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Некорректная цена монеты");
        }

        RoundingMode rounding = side == TradeSide.BUY ? RoundingMode.UP : RoundingMode.DOWN;
        BigDecimal totalQuote = amount.multiply(price).setScale(MAX_AMOUNT_SCALE, rounding);
        if (totalQuote.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Сумма сделки слишком мала");
        }

        return transactionManager.inTransaction(connection -> {
            Long firstCoinId = Math.min(usdt.getId(), coin.getId());
            Long secondCoinId = Math.max(usdt.getId(), coin.getId());

            Wallet firstWallet = walletRepository.findForUpdate(connection, userId, firstCoinId).orElse(null);
            Wallet secondWallet = walletRepository.findForUpdate(connection, userId, secondCoinId).orElse(null);

            Wallet usdtWallet = usdt.getId().equals(firstCoinId) ? firstWallet : secondWallet;
            Wallet coinWallet = coin.getId().equals(firstCoinId) ? firstWallet : secondWallet;

            BigDecimal usdtBalance = usdtWallet != null ? usdtWallet.getAmount() : BigDecimal.ZERO;
            BigDecimal coinBalance = coinWallet != null ? coinWallet.getAmount() : BigDecimal.ZERO;

            BigDecimal newUsdtBalance;
            BigDecimal newCoinBalance;

            if (side == TradeSide.BUY) {
                if (usdtBalance.compareTo(totalQuote) < 0) {
                    throw new ValidationException("Недостаточно USDT на балансе");
                }
                newUsdtBalance = usdtBalance.subtract(totalQuote).setScale(MAX_AMOUNT_SCALE, RoundingMode.HALF_UP);
                newCoinBalance = coinBalance.add(amount).setScale(MAX_AMOUNT_SCALE, RoundingMode.HALF_UP);
            }
            else {
            if (coinBalance.compareTo(amount) < 0) {
                throw new ValidationException("Недостаточно " + coin.getSymbol() + " на балансе");
            }
            newCoinBalance = coinBalance.subtract(amount).setScale(MAX_AMOUNT_SCALE, RoundingMode.HALF_UP);
            newUsdtBalance = usdtBalance.add(totalQuote).setScale(MAX_AMOUNT_SCALE, RoundingMode.HALF_UP);
        }
            walletRepository.upsert(connection, userId, usdt.getId(), newUsdtBalance);
            walletRepository.upsert(connection, userId, coin.getId(), newCoinBalance);

            Trade trade = Trade.builder()
                    .userId(userId)
                    .coinId(coin.getId())
                    .side(side)
                    .amount(amount)
                    .price(price)
                    .createdAt(System.currentTimeMillis())
                    .coin(coin)
                    .build();

            tradeRepository.save(connection, trade);
            return trade;
        });
    }

    @Override
    public List<Trade> getUserTrades(Long userId, int page, int pageSize) {
        if (userId == null) {
            throw new ValidationException("Пользователь не найден");
        }
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        int offset = (safePage - 1) * safeSize;

        return tradeRepository.findByUser(userId, safeSize, offset);
    }

    @Override
    public long countUserTrades(Long userId) {
        if (userId == null) {
            return 0;
        }
        return tradeRepository.countByUser(userId);
    }

    @Override
    public long countAllTrades() {
        return tradeRepository.count();
    }


    private BigDecimal parseAmount(String rawAmount){
        if(rawAmount == null || rawAmount.isBlank()){
            throw new ValidationException("Заполните все поля");
            }

        BigDecimal amount;
        try{
            amount = new BigDecimal(rawAmount.trim().replace(',', '.')).setScale(MAX_AMOUNT_SCALE, RoundingMode.HALF_UP);
        } catch (NumberFormatException e){
            throw new ValidationException("Количество должно быть числом");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Количество должно быть больше нуля");
        }
        return amount;

    }
}
