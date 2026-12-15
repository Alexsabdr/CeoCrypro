package service;

import dto.RegisterForm;
import dto.RegistrationResult;
import dto.SessionUser;
import exception.ValidationException;
import model.Coin;
import model.Role;
import model.User;
import repository.CoinRepository;
import repository.UserRepository;
import repository.WalletRepository;
import util.HashUtil;
import util.PasswordHasher;
import util.RecoveryPhraseGenerator;
import util.TransactionManager;

import java.math.BigDecimal;
import java.util.List;

public class UserServiceImpl implements UserService {
    private static final BigDecimal START_BALANCE = new BigDecimal("100");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final CoinRepository coinRepository;
    private final TransactionManager transactionManager;
    private final RecoveryPhraseGenerator phraseGenerator;

    public UserServiceImpl(UserRepository userRepository, WalletRepository walletRepository, CoinRepository coinRepository,
                           TransactionManager transactionManager, RecoveryPhraseGenerator phraseGenerator) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.coinRepository = coinRepository;
        this.transactionManager = transactionManager;
        this.phraseGenerator = phraseGenerator;
    }

    @Override
    public RegistrationResult register(RegisterForm form) {
        if (form.getUsername() == null || form.getFirstName() == null || form.getLastName() == null
                || form.getEmail() == null || form.getPassword() == null || form.getPasswordRepeat() == null) {
            throw new ValidationException("Заполните все поля");
        }
        String username = form.getUsername().trim();
        String firstName = form.getFirstName().trim();
        String lastName = form.getLastName().trim();
        String email = form.getEmail().trim().toLowerCase();
        String password = form.getPassword();

        if (username.isBlank() || firstName.isBlank() || lastName.isBlank() || email.isBlank() || password.isBlank()) {
            throw new ValidationException("Заполните все поля");
        }
        if (!email.contains("@")) {
            throw new ValidationException("Некорректный email");
        }
        if (username.length() < 3 || username.length() > 32) {
            throw new ValidationException("Логин от 3 до 32 символов");
        }
        if (firstName.length() > 64 || lastName.length() > 64) {
            throw new ValidationException("Имя и фамилия не длиннее 64 символов");
        }
        if (password.length() < 8) {
            throw new ValidationException("Пароль минимум от 8 символов");
        }
        if (!password.equals(form.getPasswordRepeat())) {
            throw new ValidationException("Пароли не совпадают");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ValidationException("Email уже занят");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ValidationException("Логин уже занят");
        }

        List<String> recoveryWords = phraseGenerator.generate();

        User user = User.builder()
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .passwordHash(PasswordHasher.hash(password))
                .recoveryHash(PasswordHasher.hash(phraseDigest(String.join(" ", recoveryWords))))
                .role(Role.USER)
                .build();

        Coin usdt = coinRepository.findBySymbol("USDT").orElse(null);
        if (usdt == null) {
            throw new IllegalStateException("В базе нет монеты USDT");
        }

        transactionManager.inTransaction(connection -> {
            userRepository.save(connection, user);
            walletRepository.upsert(connection, user.getId(), usdt.getId(), START_BALANCE);
            return user;
        });
        return new RegistrationResult(SessionUser.from(user), recoveryWords);
    }

    @Override
    public SessionUser login(String email, String password) {
        if (email == null || password == null || email.isBlank() || password.isBlank()) {
            throw new ValidationException("Заполните все поля");
        }

        email = email.trim().toLowerCase();

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !PasswordHasher.check(password, user.getPasswordHash())) {
            throw new ValidationException("Неверный email или пароль");
        }
        if (user.isBlocked()) {
            throw new ValidationException("Аккаунт заблокирован");
        }

        userRepository.updateLastLogin(user.getId());
        return SessionUser.from(user);
    }

    @Override
    public boolean isBlocked(Long userId) {
        if (userId == null) {
            return true;
        }
        return userRepository.findById(userId)
                .map(User::isBlocked)
                .orElse(true);
    }

    @Override
    public void recoverPassword(String email, String phrase, String password, String passwordRepeat) {
        if (email == null || phrase == null || password == null || passwordRepeat == null
                || email.isBlank() || phrase.isBlank() || password.isBlank()) {
            throw new ValidationException("Заполните все поля");
        }

        String digest = phraseDigest(phrase);
        if (digest == null) {
            throw new ValidationException("Фраза должна состоять из " + RecoveryPhraseGenerator.WORDS_COUNT + " слов");
        }
        if (password.length() < 8) {
            throw new ValidationException("Пароль минимум от 8 символов");
        }
        if (!password.equals(passwordRepeat)) {
            throw new ValidationException("Пароли не совпадают");
        }

        User user = userRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        if (user == null || !PasswordHasher.check(digest, user.getRecoveryHash())) {
            throw new ValidationException("Неверный email или фраза");
        }
        if (user.isBlocked()) {
            throw new ValidationException("Аккаунт заблокирован");
        }

        userRepository.updatePassword(user.getId(), PasswordHasher.hash(password));
    }

    private String phraseDigest(String phrase) {
        String[] words = phrase.trim().toLowerCase().split("\\s+");
        if (words.length != RecoveryPhraseGenerator.WORDS_COUNT) {
            return null;
        }
        return HashUtil.sha256(String.join(" ", words));
    }
}
