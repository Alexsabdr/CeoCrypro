package service;

import exception.ValidationException;
import model.Coin;
import model.Transfer;
import model.Wallet;
import repository.CoinRepository;
import repository.TransferRepository;
import repository.WalletRepository;
import util.TransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Pattern;

public class WalletServiceImpl implements WalletService {

    private static final BigDecimal MAX_DEPOSIT_AMOUNT = new BigDecimal("1000000");
    private static final int TRANSFERS_LIMIT = 20;
    private static final String OUR_PREFIX = "ceo";
    private static final Pattern OUR_ADDRESS = Pattern.compile("ceo[0-9a-f]{40}");
    private static final Pattern EXTERNAL_ADDRESS = Pattern.compile("[A-Za-z0-9]{26,64}");

    private final WalletRepository walletRepository;
    private final CoinRepository coinRepository;
    private final TransferRepository transferRepository;
    private final TransactionManager transactionManager;

    public WalletServiceImpl(WalletRepository walletRepository,
                             CoinRepository coinRepository,
                             TransferRepository transferRepository,
                             TransactionManager transactionManager) {
        this.walletRepository = walletRepository;
        this.coinRepository = coinRepository;
        this.transferRepository = transferRepository;
        this.transactionManager = transactionManager;
    }

    @Override
    public List<Wallet> getUserWallets(Long userId) {
        if (userId == null) {
            throw new ValidationException("Пользователь не найден");
        }
        return walletRepository.findByUser(userId);
    }

    @Override
    public BigDecimal getBalance(Long userId, Long coinId) {
        if (userId == null || coinId == null) {
            return BigDecimal.ZERO;
        }
        Wallet wallet = walletRepository.find(userId, coinId).orElse(null);
        return wallet != null ? wallet.getAmount() : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal getTotalPortfolioValue(Long userId) {
        List<Wallet> wallets = getUserWallets(userId);
        BigDecimal total = BigDecimal.ZERO;

        for (Wallet wallet : wallets) {
            if (wallet.getCoin() != null && wallet.getCoin().getPrice() != null) {
                BigDecimal coinValue = wallet.getAmount().multiply(wallet.getCoin().getPrice());
                total = total.add(coinValue);
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public void deposit(Long userId, Long coinId, String rawAmount) {
        if (userId == null || coinId == null) {
            throw new ValidationException("Заполните все поля");
        }

        BigDecimal amount = parsePositiveAmount(rawAmount);
        if (amount.compareTo(MAX_DEPOSIT_AMOUNT) > 0) {
            throw new ValidationException("Максимальная сумма пополнения — 1 000 000");
        }

        Coin coin = coinRepository.findById(coinId).orElse(null);
        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }
        if (!coin.isActive()) {
            throw new ValidationException("Монета временно недоступна");
        }
        if (!"USDT".equalsIgnoreCase(coin.getSymbol())) {
            throw new ValidationException("Пополнить можно только USDT. Монеты покупаются в разделе «Торговля»");
        }

        transactionManager.inTransaction(connection -> {
            Wallet wallet = walletRepository.findForUpdate(connection, userId, coinId).orElse(null);
            BigDecimal currentBalance = wallet != null ? wallet.getAmount() : BigDecimal.ZERO;
            BigDecimal updatedBalance = currentBalance.add(amount).setScale(8, RoundingMode.HALF_UP);

            walletRepository.upsert(connection, userId, coinId, updatedBalance);
            return null;
        });
    }

    @Override
    public void withdraw(Long userId, Long coinId, String rawAmount) {
        if (userId == null || coinId == null) {
            throw new ValidationException("Заполните все поля");
        }

        BigDecimal amount = parsePositiveAmount(rawAmount);

        Coin coin = coinRepository.findById(coinId).orElse(null);
        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }

        transactionManager.inTransaction(connection -> {
            Wallet wallet = walletRepository.findForUpdate(connection, userId, coinId).orElse(null);
            BigDecimal currentBalance = wallet != null ? wallet.getAmount() : BigDecimal.ZERO;

            if (currentBalance.compareTo(amount) < 0) {
                throw new ValidationException("Недостаточно средств на балансе " + coin.getSymbol());
            }

            checkStartBonus(coin, currentBalance, amount);

            BigDecimal updatedBalance = currentBalance.subtract(amount).setScale(8, RoundingMode.HALF_UP);
            walletRepository.upsert(connection, userId, coinId, updatedBalance);
            return null;
        });
    }

    @Override
    public String getAddress(Long userId) {
        return transferRepository.findAddress(userId)
                .orElseThrow(() -> new ValidationException("Пользователь не найден"));
    }

    @Override
    public List<Transfer> getTransfers(Long userId) {
        return transferRepository.findByAddress(getAddress(userId), TRANSFERS_LIMIT);
    }

    @Override
    public Transfer transfer(Long userId, Long coinId, String toAddress, String rawAmount) {
        if (userId == null || coinId == null || toAddress == null || toAddress.isBlank()) {
            throw new ValidationException("Заполните все поля");
        }
        BigDecimal amount = parsePositiveAmount(rawAmount);

        Coin coin = coinRepository.findById(coinId).orElse(null);
        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }

        String fromAddress = getAddress(userId);
        String target = toAddress.trim();
        Long toUserId = null;

        if (target.toLowerCase().startsWith(OUR_PREFIX)) {
            target = target.toLowerCase();
            if (!OUR_ADDRESS.matcher(target).matches()) {
                throw new ValidationException("Неверный адрес: в сети CeoCrypto адрес — это ceo и 40 символов 0-9, a-f");
            }
            toUserId = transferRepository.findUserIdByAddress(target)
                    .orElseThrow(() -> new ValidationException("Адрес не найден в сети CeoCrypto"));
        } else if (!EXTERNAL_ADDRESS.matcher(target).matches()) {
            throw new ValidationException("Неверный адрес: только латинские буквы и цифры, от 26 до 64 символов");
        }

        if (target.equals(fromAddress)) {
            throw new ValidationException("Нельзя отправить монеты на свой же адрес");
        }

        Transfer transfer = Transfer.builder()
                .fromUserId(userId)
                .toUserId(toUserId)
                .fromAddress(fromAddress)
                .toAddress(target)
                .coinId(coinId)
                .amount(amount)
                .createdAt(System.currentTimeMillis())
                .build();

        return transactionManager.inTransaction(connection -> {
            Wallet wallet = walletRepository.findForUpdate(connection, userId, coinId).orElse(null);
            BigDecimal currentBalance = wallet != null ? wallet.getAmount() : BigDecimal.ZERO;

            if (currentBalance.compareTo(amount) < 0) {
                throw new ValidationException("Недостаточно средств на балансе " + coin.getSymbol());
            }
            checkStartBonus(coin, currentBalance, amount);

            walletRepository.upsert(connection, userId, coinId,
                    currentBalance.subtract(amount).setScale(8, RoundingMode.HALF_UP));
            return transferRepository.save(connection, transfer);
        });
    }

    private void checkStartBonus(Coin coin, BigDecimal currentBalance, BigDecimal amount) {
        if (!"USDT".equalsIgnoreCase(coin.getSymbol())) {
            return;
        }
        BigDecimal withdrawable = currentBalance.subtract(START_BONUS).max(BigDecimal.ZERO);
        if (withdrawable.compareTo(amount) < 0) {
            throw new ValidationException(withdrawable.signum() == 0
                    ? "Стартовые " + START_BONUS + " USDT нельзя вывести или отправить, ими можно только торговать"
                    : "Вывести или отправить можно не больше " + withdrawable.stripTrailingZeros().toPlainString()
                            + " USDT: стартовые " + START_BONUS + " USDT остаются на бирже");
        }
    }

    private BigDecimal parsePositiveAmount(String rawAmount) {
        if (rawAmount == null || rawAmount.isBlank()) {
            throw new ValidationException("Заполните все поля");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(rawAmount.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Сумма должна быть числом");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Сумма должна быть больше нуля");
        }
        if (amount.stripTrailingZeros().scale() > 8) {
            throw new ValidationException("Не больше 8 знаков после запятой");
        }
        return amount;
    }
}