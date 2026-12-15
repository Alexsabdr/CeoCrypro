package service;

import dto.AdminStatsDto;
import model.User;

import java.util.List;

public interface AdminService {

    AdminStatsDto getStats();

    List<User> getUsers(int page, int pageSize);

    long countUsers();

    void setBlocked(Long adminId, Long targetUserId, boolean blocked);
}
