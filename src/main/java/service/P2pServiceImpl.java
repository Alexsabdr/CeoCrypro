package service;

import dto.P2pOfferDto;
import exception.ValidationException;
import model.Coin;
import model.OfferStatus;
import model.P2pOffer;
import model.TradeSide;
import model.Wallet;
import repository.CoinRepository;
import repository.P2pOfferRepository;
import repository.WalletRepository;
import util.TransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class P2pServiceImpl implements P2pService {

    private static final String QUOTE_SYMBOL = "USDT";
    private static final int SCALE = 8;
    private static final int MAX_PAGE = 100_000;
    private static final int MAX_PAGE_SIZE = 50;

    private final TransactionManager transactionManager;
    private final P2pOfferRepository p2pOfferRepository;
    private final WalletRepository walletRepository;
    private final CoinRepository coinRepository;

    public P2pServiceImpl(
            TransactionManager transactionManager,
            P2pOfferRepository p2pOfferRepository,
            WalletRepository walletRepository,
            CoinRepository coinRepository) {
        this.transactionManager = Objects.requireNonNull(transactionManager, "TransactionManager не может быть null");
        this.p2pOfferRepository = Objects.requireNonNull(p2pOfferRepository, "P2pOfferRepository не может быть null");
        this.walletRepository = Objects.requireNonNull(walletRepository, "WalletRepository не может быть null");
        this.coinRepository = Objects.requireNonNull(coinRepository, "CoinRepository не может быть null");
    }

    @Override
    public P2pOffer createOffer(Long makerId, Long coinId, TradeSide side, BigDecimal amount, BigDecimal price) {
        if (makerId == null || coinId == null) {
            throw new ValidationException("Некорректные параметры пользователя или монеты");
        }
        if (side == null) {
            throw new ValidationException("Укажите тип объявления (BUY или SELL)");
        }
        if (amount == null || price == null) {
            throw new ValidationException("Количество и цена обязательны");
        }

        BigDecimal normalizedAmount = amount.setScale(SCALE, RoundingMode.DOWN);
        BigDecimal normalizedPrice = price.setScale(SCALE, RoundingMode.DOWN);
        if (normalizedAmount.compareTo(BigDecimal.ZERO) <= 0 || normalizedPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Количество и цена должны быть больше 0");
        }

        BigDecimal totalUsdt = calculateTotalUsdt(normalizedAmount, normalizedPrice);
        if (totalUsdt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Слишком маленькая сумма сделки");
        }

        return transactionManager.inTransaction(connection -> {
            Coin coin = coinRepository.findById(connection, coinId)
                    .orElseThrow(() -> new ValidationException("Монета не найдена"));
            if (!coin.isActive() || QUOTE_SYMBOL.equalsIgnoreCase(coin.getSymbol())) {
                throw new ValidationException("P2P-торговля для этой монеты недоступна");
            }

            Long escrowCoinId;
            BigDecimal escrowAmount;
            String escrowSymbol;
            if (side == TradeSide.SELL) {
                escrowCoinId = coin.getId();
                escrowAmount = normalizedAmount;
                escrowSymbol = coin.getSymbol();
            } else {
                Coin usdt = getUsdtCoin(connection);
                escrowCoinId = usdt.getId();
                escrowAmount = totalUsdt;
                escrowSymbol = QUOTE_SYMBOL;
            }

            Wallet makerWallet = walletRepository.findForUpdate(connection, makerId, escrowCoinId)
                    .orElseThrow(() -> new ValidationException("Недостаточно " + escrowSymbol + " для создания оффера"));

            if (makerWallet.getAmount().compareTo(escrowAmount) < 0) {
                throw new ValidationException("Недостаточно " + escrowSymbol + ": доступно " + makerWallet.getAmount());
            }

            BigDecimal newBalance = makerWallet.getAmount()
                    .subtract(escrowAmount)
                    .setScale(SCALE, RoundingMode.HALF_UP);
            walletRepository.upsert(connection, makerId, escrowCoinId, newBalance);

            P2pOffer offer = P2pOffer.builder()
                    .makerId(makerId)
                    .coinId(coinId)
                    .side(side)
                    .amount(normalizedAmount)
                    .price(normalizedPrice)
                    .status(OfferStatus.OPEN)
                    .createdAt(LocalDateTime.now())
                    .coin(coin)
                    .build();

            return p2pOfferRepository.save(connection, offer);
        });
    }

    @Override
    public P2pOffer acceptOffer(Long takerId, Long offerId) {
        if (takerId == null || offerId == null) {
            throw new ValidationException("Некорректные параметры");
        }

        return transactionManager.inTransaction(connection -> {
            P2pOffer offer = p2pOfferRepository.findByIdForUpdate(connection, offerId)
                    .orElseThrow(() -> new ValidationException("Оффер не найден"));

            if (offer.getStatus() != OfferStatus.OPEN) {
                throw new ValidationException("Оффер уже закрыт или отменён");
            }
            if (takerId.equals(offer.getMakerId())) {
                throw new ValidationException("Нельзя принять собственный оффер");
            }

            Coin coin = coinRepository.findById(connection, offer.getCoinId())
                    .orElseThrow(() -> new IllegalStateException("Монета оффера id=" + offerId + " не найдена"));
            if (!coin.isActive()) {
                throw new ValidationException("Торговля по монете " + coin.getSymbol() + " приостановлена");
            }
            Coin usdt = getUsdtCoin(connection);
            BigDecimal totalUsdt = calculateTotalUsdt(offer.getAmount(), offer.getPrice());

            boolean isMakerSell = offer.getSide() == TradeSide.SELL;
            Long takerPaysCoinId = isMakerSell ? usdt.getId() : coin.getId();
            BigDecimal takerPaysAmount = isMakerSell ? totalUsdt : offer.getAmount();
            String takerPaysSymbol = isMakerSell ? QUOTE_SYMBOL : coin.getSymbol();

            Long takerGetsCoinId = isMakerSell ? coin.getId() : usdt.getId();
            BigDecimal takerGetsAmount = isMakerSell ? offer.getAmount() : totalUsdt;

            WalletKey takerPayKey = new WalletKey(takerId, takerPaysCoinId);
            WalletKey makerReceiveKey = new WalletKey(offer.getMakerId(), takerPaysCoinId);
            WalletKey takerReceiveKey = new WalletKey(takerId, takerGetsCoinId);

            Map<WalletKey, BigDecimal> balances = lockWalletsInOrder(
                    connection, takerPayKey, makerReceiveKey, takerReceiveKey);

            BigDecimal takerPayBalance = balances.get(takerPayKey);
            if (takerPayBalance.compareTo(takerPaysAmount) < 0) {
                throw new ValidationException("Недостаточно " + takerPaysSymbol + ": доступно " + takerPayBalance);
            }

            walletRepository.upsert(connection, takerPayKey.userId(), takerPayKey.coinId(),
                    takerPayBalance.subtract(takerPaysAmount).setScale(SCALE, RoundingMode.HALF_UP));

            walletRepository.upsert(connection, makerReceiveKey.userId(), makerReceiveKey.coinId(),
                    balances.get(makerReceiveKey).add(takerPaysAmount).setScale(SCALE, RoundingMode.HALF_UP));

            walletRepository.upsert(connection, takerReceiveKey.userId(), takerReceiveKey.coinId(),
                    balances.get(takerReceiveKey).add(takerGetsAmount).setScale(SCALE, RoundingMode.HALF_UP));

            offer.setTakerId(takerId);
            offer.setStatus(OfferStatus.COMPLETED);
            offer.setCompletedAt(LocalDateTime.now());
            offer.setCoin(coin);
            p2pOfferRepository.update(connection, offer);

            return offer;
        });
    }

    @Override
    public P2pOffer cancelOffer(Long makerId, Long offerId) {
        if (makerId == null || offerId == null) {
            throw new ValidationException("Некорректные параметры");
        }

        return transactionManager.inTransaction(connection -> {
            P2pOffer offer = p2pOfferRepository.findByIdForUpdate(connection, offerId)
                    .filter(o -> makerId.equals(o.getMakerId()))
                    .orElseThrow(() -> new ValidationException("Оффер не найден"));

            if (offer.getStatus() != OfferStatus.OPEN) {
                throw new ValidationException("Оффер уже закрыт или отменён");
            }

            Long refundCoinId;
            BigDecimal refundAmount;
            if (offer.getSide() == TradeSide.SELL) {
                refundCoinId = offer.getCoinId();
                refundAmount = offer.getAmount();
            } else {
                refundCoinId = getUsdtCoin(connection).getId();
                refundAmount = calculateTotalUsdt(offer.getAmount(), offer.getPrice());
            }

            BigDecimal currentBalance = walletRepository.findForUpdate(connection, makerId, refundCoinId)
                    .map(Wallet::getAmount)
                    .orElse(BigDecimal.ZERO);
            BigDecimal updatedBalance = currentBalance.add(refundAmount).setScale(SCALE, RoundingMode.HALF_UP);
            walletRepository.upsert(connection, makerId, refundCoinId, updatedBalance);

            offer.setStatus(OfferStatus.CANCELLED);
            offer.setCompletedAt(LocalDateTime.now());
            p2pOfferRepository.update(connection, offer);

            return offer;
        });
    }

    @Override
    public List<P2pOfferDto> getOpenOffers(Long currentUserId, Long coinId, TradeSide side, int page, int size) {
        int safePage = Math.min(Math.max(1, page), MAX_PAGE);
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int offset = (safePage - 1) * safeSize;

        return p2pOfferRepository.findOpenOffers(coinId, side, safeSize, offset).stream()
                .map(offer -> toDto(offer, currentUserId))
                .toList();
    }

    @Override
    public long countOpenOffers(Long coinId, TradeSide side) {
        return p2pOfferRepository.countOpenOffers(coinId, side);
    }

    @Override
    public List<P2pOffer> getUserOffers(Long userId, int page, int size) {
        if (userId == null) {
            return List.of();
        }
        int safePage = Math.min(Math.max(1, page), MAX_PAGE);
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int offset = (safePage - 1) * safeSize;
        return p2pOfferRepository.findByUser(userId, safeSize, offset);
    }

    @Override
    public long countUserOffers(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return p2pOfferRepository.countByUser(userId);
    }

    private Map<WalletKey, BigDecimal> lockWalletsInOrder(Connection connection, WalletKey... keys) {
        WalletKey[] sorted = keys.clone();
        Arrays.sort(sorted);

        Map<WalletKey, BigDecimal> balances = new HashMap<>(sorted.length);
        for (WalletKey key : sorted) {
            BigDecimal amount = walletRepository.findForUpdate(connection, key.userId(), key.coinId())
                    .map(Wallet::getAmount)
                    .orElse(BigDecimal.ZERO);
            balances.put(key, amount);
        }
        return balances;
    }

    private P2pOfferDto toDto(P2pOffer offer, Long currentUserId) {
        return P2pOfferDto.builder()
                .id(offer.getId())
                .makerUsername(offer.getMakerUsername())
                .coinSymbol(offer.getCoin() != null ? offer.getCoin().getSymbol() : null)
                .side(offer.getSide())
                .amount(offer.getAmount())
                .price(offer.getPrice())
                .totalUsdt(calculateTotalUsdt(offer.getAmount(), offer.getPrice()))
                .mine(currentUserId != null && currentUserId.equals(offer.getMakerId()))
                .createdAt(toDate(offer.getCreatedAt()))
                .build();
    }

    private BigDecimal calculateTotalUsdt(BigDecimal amount, BigDecimal price) {
        return amount.multiply(price).setScale(SCALE, RoundingMode.HALF_UP);
    }

    private Date toDate(LocalDateTime dateTime) {
        return dateTime == null ? null : Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private Coin getUsdtCoin(Connection connection) {
        return coinRepository.findBySymbol(connection, QUOTE_SYMBOL)
                .orElseThrow(() -> new IllegalStateException("Базовая валюта USDT не найдена в БД"));
    }

    private static final class WalletKey implements Comparable<WalletKey> {
        private final long userId;
        private final long coinId;

        private WalletKey(long userId, long coinId) {
            this.userId = userId;
            this.coinId = coinId;
        }

        private long userId() {
            return userId;
        }

        private long coinId() {
            return coinId;
        }

        @Override
        public int compareTo(WalletKey other) {
            int byUser = Long.compare(this.userId, other.userId);
            return byUser != 0 ? byUser : Long.compare(this.coinId, other.coinId);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof WalletKey other)) return false;
            return userId == other.userId && coinId == other.coinId;
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, coinId);
        }
    }
}