package service;

import dto.AdminStatsDto;
import exception.ValidationException;
import model.Role;
import model.User;
import repository.BlockRepository;
import repository.P2pOfferRepository;
import repository.PositionRepository;
import repository.TradeRepository;
import repository.UserRepository;

import java.util.List;

public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final TradeRepository tradeRepository;
    private final BlockRepository blockRepository;
    private final PositionRepository positionRepository;
    private final P2pOfferRepository p2pOfferRepository;

    public AdminServiceImpl(UserRepository userRepository,
                            TradeRepository tradeRepository,
                            BlockRepository blockRepository,
                            PositionRepository positionRepository,
                            P2pOfferRepository p2pOfferRepository) {
        this.userRepository = userRepository;
        this.tradeRepository = tradeRepository;
        this.blockRepository = blockRepository;
        this.positionRepository = positionRepository;
        this.p2pOfferRepository = p2pOfferRepository;
    }

    @Override
    public AdminStatsDto getStats() {
        return AdminStatsDto.builder()
                .usersCount(userRepository.count())
                .tradesCount(tradeRepository.count())
                .blocksCount(blockRepository.count())
                .openPositions(positionRepository.countOpen())
                .openOffers(p2pOfferRepository.countOpenOffers(null, null))
                .build();
    }

    @Override
    public List<User> getUsers(int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(pageSize, 100));
        return userRepository.findAll(safeSize, (safePage - 1) * safeSize);
    }

    @Override
    public long countUsers() {
        return userRepository.count();
    }

    @Override
    public void setBlocked(Long adminId, Long targetUserId, boolean blocked) {
        if (targetUserId == null) {
            throw new ValidationException("Пользователь не найден");
        }
        if (blocked && targetUserId.equals(adminId)) {
            throw new ValidationException("Нельзя заблокировать самого себя");
        }

        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ValidationException("Пользователь не найден"));
        if (blocked && target.getRole() == Role.ADMIN) {
            throw new ValidationException("Нельзя заблокировать администратора");
        }

        userRepository.setBlocked(targetUserId, blocked);
    }
}
