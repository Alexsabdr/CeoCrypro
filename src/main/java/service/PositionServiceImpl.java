package service;

import exception.ValidationException;
import model.Coin;
import model.Position;
import model.PositionSide;
import model.PositionStatus;
import model.Wallet;
import repository.CoinRepository;
import repository.PositionRepository;
import repository.WalletRepository;
import util.TransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PositionServiceImpl implements PositionService {

    private static final Logger LOG = Logger.getLogger(PositionServiceImpl.class.getName());

    private static final String QUOTE_SYMBOL = "USDT";
    private static final int SCALE = 8;
    private static final int MIN_LEVERAGE = 1;
    private static final int MAX_LEVERAGE = 20;
    private static final int MAX_PAGE = 100_000;
    private static final int MAX_PAGE_SIZE = 50;
    private static final BigDecimal LIQUIDATION_THRESHOLD = new BigDecimal("0.90");

    private final TransactionManager transactionManager;
    private final PositionRepository positionRepository;
    private final WalletRepository walletRepository;
    private final CoinRepository coinRepository;

    public PositionServiceImpl(
            TransactionManager transactionManager,
            PositionRepository positionRepository,
            WalletRepository walletRepository,
            CoinRepository coinRepository) {
        this.transactionManager = transactionManager;
        this.positionRepository = positionRepository;
        this.walletRepository = walletRepository;
        this.coinRepository = coinRepository;
    }

    @Override
    public Position openPosition(Long userId, Long coinId, PositionSide side, BigDecimal margin, int leverage) {
        if (userId == null || coinId == null) {
            throw new ValidationException("Некорректные параметры пользователя или монеты");
        }
        if (side == null) {
            throw new ValidationException("Направление позиции обязательно (LONG или SHORT)");
        }
        if (margin == null) {
            throw new ValidationException("Маржа должна быть указана");
        }
        BigDecimal normalizedMargin = margin.setScale(SCALE, RoundingMode.DOWN);
        if (normalizedMargin.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Маржа должна быть больше 0");
        }
        if (leverage < MIN_LEVERAGE || leverage > MAX_LEVERAGE) {
            throw new ValidationException("Плечо должно быть от " + MIN_LEVERAGE + " до " + MAX_LEVERAGE);
        }

        return transactionManager.inTransaction(connection -> {
            Coin coin = coinRepository.findById(connection, coinId)
                    .orElseThrow(() -> new ValidationException("Монета не найдена"));
            if (!coin.isActive() || QUOTE_SYMBOL.equalsIgnoreCase(coin.getSymbol())) {
                throw new ValidationException("Торговля фьючерсами для этой монеты недоступна");
            }
            if (coin.getPrice() == null || coin.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Некорректная текущая цена монеты " + coin.getSymbol());
            }

            Coin usdt = getUsdtCoin(connection);

            Wallet usdtWallet = walletRepository.findForUpdate(connection, userId, usdt.getId())
                    .orElseThrow(() -> new ValidationException("Недостаточно USDT для открытия позиции"));

            if (usdtWallet.getAmount().compareTo(normalizedMargin) < 0) {
                throw new ValidationException("Недостаточно USDT: доступно " + usdtWallet.getAmount());
            }

            BigDecimal newBalance = usdtWallet.getAmount()
                    .subtract(normalizedMargin)
                    .setScale(SCALE, RoundingMode.HALF_UP);
            walletRepository.upsert(connection, userId, usdt.getId(), newBalance);

            Position position = Position.builder()
                    .userId(userId)
                    .coinId(coinId)
                    .side(side)
                    .leverage(leverage)
                    .margin(normalizedMargin)
                    .entryPrice(coin.getPrice())
                    .status(PositionStatus.OPEN)
                    .openedAt(LocalDateTime.now())
                    .coin(coin)
                    .build();

            return positionRepository.save(connection, position);
        });
    }

    @Override
    public Position closePosition(Long userId, Long positionId) {
        if (userId == null || positionId == null) {
            throw new ValidationException("Некорректные параметры");
        }

        return transactionManager.inTransaction(connection -> {
            Position position = positionRepository.findByIdForUpdate(connection, positionId)
                    .filter(p -> userId.equals(p.getUserId()))
                    .orElseThrow(() -> new ValidationException("Позиция не найдена"));

            if (position.getStatus() != PositionStatus.OPEN) {
                throw new ValidationException("Позиция уже закрыта или ликвидирована");
            }

            Coin coin = coinRepository.findById(connection, position.getCoinId())
                    .orElseThrow(() -> new IllegalStateException("Монета позиции id=" + positionId + " не найдена"));
            BigDecimal closePrice = coin.getPrice();
            if (closePrice == null || closePrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("Некорректная текущая цена монеты " + coin.getSymbol());
            }
            position.setCoin(coin);

            if (isLiquidationTriggered(position, closePrice)) {
                return liquidateLockedPosition(connection, position, closePrice);
            }

            BigDecimal pnl = calculatePnl(position, closePrice);
            BigDecimal payout = position.getMargin()
                    .add(pnl)
                    .setScale(SCALE, RoundingMode.DOWN)
                    .max(BigDecimal.ZERO);

            position.setClosePrice(closePrice);
            position.setStatus(PositionStatus.CLOSED);
            position.setClosedAt(LocalDateTime.now());
            positionRepository.update(connection, position);

            if (payout.compareTo(BigDecimal.ZERO) > 0) {
                Coin usdt = getUsdtCoin(connection);
                BigDecimal currentUsdt = walletRepository.findForUpdate(connection, userId, usdt.getId())
                        .map(Wallet::getAmount)
                        .orElse(BigDecimal.ZERO);
                BigDecimal updatedUsdt = currentUsdt.add(payout).setScale(SCALE, RoundingMode.HALF_UP);
                walletRepository.upsert(connection, userId, usdt.getId(), updatedUsdt);
            }

            return position;
        });
    }

    @Override
    public BigDecimal calculatePnl(Position position, BigDecimal currentPrice) {
        validatePositionForMath(position);
        if (currentPrice == null || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Текущая цена должна быть больше 0");
        }

        BigDecimal positionVolume = position.getMargin()
                .multiply(BigDecimal.valueOf(position.getLeverage()));

        BigDecimal priceDiff = position.getSide() == PositionSide.LONG
                ? currentPrice.subtract(position.getEntryPrice())
                : position.getEntryPrice().subtract(currentPrice);

        return positionVolume
                .multiply(priceDiff)
                .divide(position.getEntryPrice(), SCALE, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateLiquidationPrice(Position position) {
        validatePositionForMath(position);

        BigDecimal moveRatio = LIQUIDATION_THRESHOLD.divide(
                BigDecimal.valueOf(position.getLeverage()), SCALE, RoundingMode.HALF_UP);

        BigDecimal factor = position.getSide() == PositionSide.LONG
                ? BigDecimal.ONE.subtract(moveRatio)
                : BigDecimal.ONE.add(moveRatio);

        return position.getEntryPrice().multiply(factor).setScale(SCALE, RoundingMode.HALF_UP);
    }

    @Override
    public int liquidateExpiredPositions() {
        List<Position> openPositions = positionRepository.findAllOpen();
        int liquidatedCount = 0;

        for (Position pos : openPositions) {
            if (pos.getCoin() == null || pos.getCoin().getPrice() == null) {
                continue;
            }
            if (!isLiquidationTriggered(pos, pos.getCoin().getPrice())) {
                continue;
            }
            if (tryLiquidatePosition(pos.getId())) {
                liquidatedCount++;
            }
        }
        return liquidatedCount;
    }

    @Override
    public List<Position> getOpenPositions(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return positionRepository.findByUserAndStatus(userId, PositionStatus.OPEN);
    }

    @Override
    public List<Position> getClosedPositions(Long userId, int page, int size) {
        if (userId == null) {
            return List.of();
        }
        int safePage = Math.min(Math.max(1, page), MAX_PAGE);
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int offset = (safePage - 1) * safeSize;
        return positionRepository.findClosedByUser(userId, safeSize, offset);
    }

    @Override
    public long countClosedPositions(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return positionRepository.countClosedByUser(userId);
    }

    private boolean tryLiquidatePosition(Long positionId) {
        try {
            return Boolean.TRUE.equals(transactionManager.inTransaction(connection -> {
                Position locked = positionRepository.findByIdForUpdate(connection, positionId).orElse(null);
                if (locked == null || locked.getStatus() != PositionStatus.OPEN) {
                    return false;
                }

                Coin freshCoin = coinRepository.findById(connection, locked.getCoinId()).orElse(null);
                if (freshCoin == null || !isLiquidationTriggered(locked, freshCoin.getPrice())) {
                    return false;
                }

                liquidateLockedPosition(connection, locked, freshCoin.getPrice());
                return true;
            }));
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Не удалось ликвидировать позицию id=" + positionId, e);
            return false;
        }
    }

    private Position liquidateLockedPosition(Connection connection, Position locked, BigDecimal closePrice) {
        locked.setClosePrice(closePrice);
        locked.setStatus(PositionStatus.LIQUIDATED);
        locked.setClosedAt(LocalDateTime.now());
        positionRepository.update(connection, locked);
        return locked;
    }

    private boolean isLiquidationTriggered(Position position, BigDecimal currentPrice) {
        if (currentPrice == null || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal liqPrice = calculateLiquidationPrice(position);
        return position.getSide() == PositionSide.LONG
                ? currentPrice.compareTo(liqPrice) <= 0
                : currentPrice.compareTo(liqPrice) >= 0;
    }

    private void validatePositionForMath(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Позиция не может быть null");
        }
        if (position.getSide() == null) {
            throw new IllegalArgumentException("Не задано направление позиции");
        }
        if (position.getMargin() == null || position.getMargin().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Некорректная маржа позиции");
        }
        if (position.getEntryPrice() == null || position.getEntryPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Некорректная цена входа позиции");
        }
        if (position.getLeverage() <= 0) {
            throw new IllegalArgumentException("Некорректное плечо позиции");
        }
    }

    private Coin getUsdtCoin(Connection connection) {
        return coinRepository.findBySymbol(connection, QUOTE_SYMBOL)
                .orElseThrow(() -> new IllegalStateException("Базовая валюта USDT не найдена в БД"));
    }
}