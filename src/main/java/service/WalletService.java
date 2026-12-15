package service;

import model.Transfer;
import model.Wallet;

import java.math.BigDecimal;
import java.util.List;

public interface WalletService {

    BigDecimal START_BONUS = new BigDecimal("100");

    List<Wallet> getUserWallets(Long userId);

    BigDecimal getBalance(Long userId, Long coinId);

    BigDecimal getTotalPortfolioValue(Long userId);

    void deposit(Long userId, Long coinId, String rawAmount);

    void withdraw(Long userId, Long coinId, String rawAmount);

    String getAddress(Long userId);

    List<Transfer> getTransfers(Long userId);

    Transfer transfer(Long userId, Long coinId, String toAddress, String rawAmount);
}