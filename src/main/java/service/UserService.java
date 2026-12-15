package service;

import dto.RegisterForm;
import dto.RegistrationResult;
import dto.SessionUser;

public interface UserService {
    RegistrationResult register(RegisterForm form);
    SessionUser login(String email, String password);
    boolean isBlocked(Long userId);
    void recoverPassword(String email, String phrase, String password, String passwordRepeat);
}
