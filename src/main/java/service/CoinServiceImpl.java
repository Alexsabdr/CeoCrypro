package service;

import dto.CoinForm;
import exception.ValidationException;
import model.Coin;
import repository.CoinRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class CoinServiceImpl implements CoinService {

    private static final BigDecimal MIN_PRICE = new BigDecimal("0.00000001");
    private static final BigDecimal MAX_VOLATILITY = new BigDecimal("0.5");

    private static final double SIMULATED_SECONDS_PER_TICK = 300;
    private static final double SECONDS_PER_DAY = 86_400;
    private static final double MARKET_CORRELATION = 0.6;
    private static final double MEAN_REVERSION = 0.001;

    private final Map<Long, Double> anchors = new ConcurrentHashMap<>();

    private final CoinRepository coinRepository;
    private final FileService fileService;

    public CoinServiceImpl(CoinRepository coinRepository, FileService fileService) {
        this.coinRepository = coinRepository;
        this.fileService = fileService;
    }

    @Override
    public List<Coin> findActive() {
        return coinRepository.findActive(true);
    }

    @Override
    public Coin findById(Long id) {
        Coin coin = coinRepository.findById(id).orElse(null);
        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }
        return coin;
    }

    @Override
    public List<Coin> findAll() {
        return coinRepository.findAll();
    }

    @Override
    public void create(CoinForm form) {
        Coin coin = validate(form, null);
        coinRepository.save(coin);
    }

    @Override
    public void update(CoinForm form) {
        if (form.getId() == null || form.getId().isBlank()) {
            throw new ValidationException("Монета не найдена");
        }

        Long id;
        try {
            id = Long.parseLong(form.getId().trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Некорректный ID монеты");
        }

        Coin existing = coinRepository.findById(id).orElse(null);
        if (existing == null) {
            throw new ValidationException("Монета не найдена");
        }

        Coin validated = validate(form, id);
        if ("USDT".equalsIgnoreCase(existing.getSymbol())) {
            if (!"USDT".equalsIgnoreCase(validated.getSymbol())) {
                throw new ValidationException("Нельзя изменить символ базовой валюты USDT");
            }
            if (!validated.isActive()) {
                throw new ValidationException("Базовую валюту USDT нельзя выключить");
            }
        }

        Coin updateCoin = Coin.builder()
                .id(id)
                .symbol(validated.getSymbol())
                .name(validated.getName())
                .description(validated.getDescription())
                .price(validated.getPrice())
                .volatility(validated.getVolatility())
                .active(validated.isActive())
                .build();

        coinRepository.update(updateCoin);
        anchors.remove(id);
    }

    @Override
    public void delete(Long id) {
        if (id == null) {
            throw new ValidationException("ID монеты не указан");
        }
        Coin coin = coinRepository.findById(id).orElse(null);
        if (coin == null) {
            throw new ValidationException("Монета не найдена");
        }
        if ("USDT".equalsIgnoreCase(coin.getSymbol())) {
            throw new ValidationException("Базовую валюту USDT нельзя удалить");
        }
        if (coinRepository.isUsed(id)) {
            throw new ValidationException("Монета используется, её можно только выключить");
        }
        coinRepository.delete(id);
    }

    @Override
    public void updateIcon(Long coinId, Long fileId) {
        if (fileId == null) {
            return;
        }
        Coin coin = findById(coinId);
        Long oldIconId = coin.getIconFileId();
        coinRepository.updateIcon(coinId, fileId);
        if (oldIconId != null && !oldIconId.equals(fileId)) {
            fileService.deleteInternal(oldIconId);
        }
    }

    @Override
    public void simulateMarket() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double stepScale = Math.sqrt(SIMULATED_SECONDS_PER_TICK / SECONDS_PER_DAY);
        double market = random.nextGaussian();

        for (Coin coin : coinRepository.findActive(true)) {
            if ("USDT".equalsIgnoreCase(coin.getSymbol())) {
                continue;
            }
            if (coin.getPrice() == null || coin.getVolatility() == null
                    || coin.getVolatility().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            double price = coin.getPrice().doubleValue();
            double anchor = anchors.computeIfAbsent(coin.getId(), id -> price);
            double stepVol = coin.getVolatility().doubleValue() * stepScale;

            double z = "BTC".equalsIgnoreCase(coin.getSymbol())
                    ? market
                    : MARKET_CORRELATION * market
                      + Math.sqrt(1 - MARKET_CORRELATION * MARKET_CORRELATION) * random.nextGaussian();

            double pull = MEAN_REVERSION * Math.log(anchor / price);

            double next = price * Math.exp(pull + stepVol * z);

            BigDecimal nextPrice = BigDecimal.valueOf(next).setScale(8, RoundingMode.HALF_UP);
            if (nextPrice.compareTo(MIN_PRICE) < 0) {
                nextPrice = MIN_PRICE;
            }
            coinRepository.updatePrice(coin.getId(), nextPrice);
        }
    }

    private Coin validate(CoinForm form, Long editingId) {
        if (form.getSymbol() == null || form.getSymbol().isBlank()
                || form.getName() == null || form.getName().isBlank()
                || form.getPrice() == null || form.getPrice().isBlank()
                || form.getVolatility() == null || form.getVolatility().isBlank()) {
            throw new ValidationException("Заполните все поля");
        }

        String symbol = form.getSymbol().trim().toUpperCase();
        if (symbol.length() < 2 || symbol.length() > 10) {
            throw new ValidationException("Символ от 2 до 10 знаков");
        }

        String name = form.getName().trim();
        if (name.length() < 2 || name.length() > 64) {
            throw new ValidationException("Название должно быть от 2 до 64 символов");
        }

        BigDecimal price;
        try {
            price = new BigDecimal(form.getPrice().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Цена должна быть числом");
        }
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Цена должна быть больше нуля");
        }

        BigDecimal volatility;
        try {
            volatility = new BigDecimal(form.getVolatility().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Волатильность должна быть числом");
        }
        if (volatility.compareTo(BigDecimal.ZERO) < 0 || volatility.compareTo(MAX_VOLATILITY) > 0) {
            throw new ValidationException("Волатильность от 0 до 0.5");
        }

        Coin found = coinRepository.findBySymbol(symbol).orElse(null);
        if (found != null && !found.getId().equals(editingId)) {
            throw new ValidationException("Монета с таким символом уже есть");
        }

        return Coin.builder()
                .symbol(symbol)
                .name(name)
                .description(form.getDescription())
                .price(price)
                .volatility(volatility)
                .active(form.isActive())
                .build();
    }
}
