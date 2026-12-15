package service;

import dto.PortfolioDto;
import model.User;

public interface ProfileService {

    User getUser(Long userId);

    PortfolioDto getPortfolio(Long userId);

    void updateProfile(Long userId, String firstName, String lastName);

    void updateAvatar(Long userId, Long fileId);
}
