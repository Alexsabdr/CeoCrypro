package service;

import dto.HoldingDto;
import dto.PortfolioDto;
import exception.ValidationException;
import model.User;
import model.Wallet;
import repository.UserRepository;
import repository.WalletRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class ProfileServiceImpl implements ProfileService {

    private static final BigDecimal START_BALANCE = new BigDecimal("100");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final FileService fileService;

    public ProfileServiceImpl(UserRepository userRepository,
                              WalletRepository walletRepository,
                              FileService fileService) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.fileService = fileService;
    }

    @Override
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Пользователь не найден"));
    }

    @Override
    public PortfolioDto getPortfolio(Long userId) {
        List<Wallet> wallets = walletRepository.findByUser(userId);
        BigDecimal total = BigDecimal.ZERO;

        List<HoldingDto> holdings = new ArrayList<>();
        for (Wallet wallet : wallets) {
            if (wallet.getCoin() == null || wallet.getCoin().getPrice() == null) {
                continue;
            }
            BigDecimal value = wallet.getAmount()
                    .multiply(wallet.getCoin().getPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(value);
            holdings.add(HoldingDto.builder()
                    .coin(wallet.getCoin())
                    .amount(wallet.getAmount())
                    .valueUsdt(value)
                    .sharePercent(BigDecimal.ZERO)
                    .build());
        }

        if (total.compareTo(BigDecimal.ZERO) > 0) {
            for (HoldingDto holding : holdings) {
                BigDecimal share = holding.getValueUsdt()
                        .multiply(HUNDRED)
                        .divide(total, 1, RoundingMode.HALF_UP);
                holding.setSharePercent(share);
            }
        }

        BigDecimal totalRounded = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal profitUsdt = totalRounded.subtract(START_BALANCE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal profitPercent = profitUsdt
                .multiply(HUNDRED)
                .divide(START_BALANCE, 2, RoundingMode.HALF_UP);

        return PortfolioDto.builder()
                .holdings(holdings)
                .totalUsdt(totalRounded)
                .profitUsdt(profitUsdt)
                .profitPercent(profitPercent)
                .build();
    }

    @Override
    public void updateProfile(Long userId, String firstName, String lastName) {
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new ValidationException("Заполните имя и фамилию");
        }
        String cleanFirst = firstName.trim();
        String cleanLast = lastName.trim();
        if (cleanFirst.length() > 64 || cleanLast.length() > 64) {
            throw new ValidationException("Имя и фамилия не длиннее 64 символов");
        }
        userRepository.updateProfile(userId, cleanFirst, cleanLast);
    }

    @Override
    public void updateAvatar(Long userId, Long fileId) {
        if (fileId == null) {
            return;
        }
        User user = getUser(userId);
        Long oldAvatarId = user.getAvatarFileId();
        userRepository.updateAvatar(userId, fileId);
        if (oldAvatarId != null && !oldAvatarId.equals(fileId)) {
            fileService.deleteInternal(oldAvatarId);
        }
    }
}
