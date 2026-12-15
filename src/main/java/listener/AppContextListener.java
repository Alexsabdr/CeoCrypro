package listener;

import dto.BlockDto;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import repository.*;
import service.*;
import util.MarketDataLoader;
import util.PriceHistory;
import util.RecoveryPhraseGenerator;
import util.TransactionManager;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    private static final int DEFAULT_BLOCK_DIFFICULTY = 4;
    private static final int DEFAULT_MARKET_INTERVAL_SECONDS = 5;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 10;
    private static final int AUTO_MINE_SECONDS = 60;

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        try {
            Properties dbProperties = loadOptionalProperties("db.properties");
            Properties appProperties = loadOptionalProperties("app.properties");

            DataSource dataSource = createDataSource(context, dbProperties);
            checkDatabaseConnection(dataSource);

            TransactionManager transactionManager = new TransactionManager(dataSource);

            FileRepository fileRepository = new FileRepositoryImpl(dataSource);
            UserRepository userRepository = new UserRepositoryImpl(dataSource);
            CoinRepository coinRepository = new CoinRepositoryImpl(dataSource);
            WalletRepository walletRepository = new WalletRepositoryImpl(dataSource);
            TradeRepository tradeRepository = new TradeRepositoryImpl(dataSource);
            PositionRepository positionRepository = new PositionRepositoryImpl(dataSource);
            P2pOfferRepository p2pOfferRepository = new P2pOfferRepositoryImpl(dataSource);
            BlockRepository blockRepository = new BlockRepositoryImpl(dataSource);
            SupportTicketRepository supportTicketRepository = new SupportTicketRepositoryImpl(dataSource);
            TicketMessageRepository ticketMessageRepository = new TicketMessageRepositoryImpl(dataSource);
            RecoveryWordRepository recoveryWordRepository = new RecoveryWordRepositoryImpl(dataSource);
            WatchlistRepository watchlistRepository = new WatchlistRepositoryImpl(dataSource);
            TransferRepository transferRepository = new TransferRepositoryImpl(dataSource);

            String uploadDirectory = setting(
                    context,
                    appProperties,
                    "upload.dir",
                    "UPLOAD_DIR",
                    Path.of(System.getProperty("user.home"), ".ceocrypto", "uploads").toString()
            );

            int blockDifficulty = positiveIntSetting(
                    context,
                    appProperties,
                    "blockchain.difficulty",
                    "BLOCKCHAIN_DIFFICULTY",
                    DEFAULT_BLOCK_DIFFICULTY
            );

            int marketInterval = positiveIntSetting(
                    context,
                    appProperties,
                    "liquidation.interval.seconds",
                    "LIQUIDATION_INTERVAL_SECONDS",
                    DEFAULT_MARKET_INTERVAL_SECONDS
            );

            FileService fileService = new FileServiceImpl(fileRepository, Path.of(uploadDirectory));
            RecoveryPhraseGenerator phraseGenerator = new RecoveryPhraseGenerator(recoveryWordRepository);
            UserService userService = new UserServiceImpl(userRepository, walletRepository, coinRepository, transactionManager, phraseGenerator);
            CoinService coinService = new CoinServiceImpl(coinRepository, fileService);
            WalletService walletService = new WalletServiceImpl(walletRepository, coinRepository, transferRepository, transactionManager);
            TradeService tradeService = new TradeServiceImpl(transactionManager, tradeRepository, coinRepository, walletRepository);
            PositionService positionService = new PositionServiceImpl(transactionManager, positionRepository, walletRepository, coinRepository);
            P2pService p2pService = new P2pServiceImpl(transactionManager, p2pOfferRepository, walletRepository, coinRepository);
            BlockService blockService = new BlockServiceImpl(transactionManager, blockRepository, transferRepository, walletRepository, blockDifficulty);
            SupportService supportService = new SupportServiceImpl(transactionManager, supportTicketRepository, ticketMessageRepository, userRepository, fileRepository);
            AdminService adminService = new AdminServiceImpl(userRepository, tradeRepository, blockRepository, positionRepository, p2pOfferRepository);
            ProfileService profileService = new ProfileServiceImpl(userRepository, walletRepository, fileService);
            WatchlistService watchlistService = new WatchlistServiceImpl(watchlistRepository, coinRepository);

            context.setAttribute("dataSource", dataSource);
            context.setAttribute("transactionManager", transactionManager);

            context.setAttribute("fileService", fileService);
            context.setAttribute("userService", userService);
            context.setAttribute("coinService", coinService);
            context.setAttribute("walletService", walletService);
            context.setAttribute("tradeService", tradeService);
            context.setAttribute("positionService", positionService);
            context.setAttribute("p2pService", p2pService);
            context.setAttribute("blockService", blockService);
            context.setAttribute("supportService", supportService);
            context.setAttribute("adminService", adminService);
            context.setAttribute("profileService", profileService);
            context.setAttribute("watchlistService", watchlistService);

            PriceHistory priceHistory = new PriceHistory();
            new MarketDataLoader().load(coinService.findActive(), coinRepository, priceHistory);
            priceHistory.record(coinService.findActive());
            context.setAttribute("priceHistory", priceHistory);

            startMarketScheduler(coinService, positionService, priceHistory, marketInterval);
            startAutoMining(blockService);

            LOG.info("CeoCrypto успешно инициализировано");
        } catch (Exception e) {
            shutdownScheduler();
            LOG.log(Level.SEVERE, "Не удалось инициализировать CeoCrypto", e);
            throw new IllegalStateException("Ошибка запуска CeoCrypto: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        shutdownScheduler();

        context.removeAttribute("dataSource");
        context.removeAttribute("transactionManager");
        context.removeAttribute("fileService");
        context.removeAttribute("userService");
        context.removeAttribute("coinService");
        context.removeAttribute("walletService");
        context.removeAttribute("tradeService");
        context.removeAttribute("positionService");
        context.removeAttribute("p2pService");
        context.removeAttribute("blockService");
        context.removeAttribute("supportService");
        context.removeAttribute("adminService");
        context.removeAttribute("profileService");
        context.removeAttribute("watchlistService");

        LOG.info("CeoCrypto остановлено");
    }

    private Properties loadOptionalProperties(String fileName) {
        Properties properties = new Properties();
        try (InputStream input = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(fileName)) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать " + fileName, e);
        }
        return properties;
    }

    private DataSource createDataSource(ServletContext context, Properties properties) {
        String url = setting(context, properties, "db.url", "DB_URL", null);
        String username = setting(context, properties, "db.username", "DB_USERNAME", null);
        String password = passwordSetting(context, properties, "db.password", "DB_PASSWORD");
        String driver = setting(context, properties, "db.driver", "DB_DRIVER", "org.postgresql.Driver");

        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Не задан db.url в db.properties или DB_URL");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Не задан db.username в db.properties или DB_USERNAME");
        }
        if (password == null) {
            throw new IllegalStateException("Не задан db.password в db.properties или DB_PASSWORD");
        }

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName(driver);
        dataSource.setUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        return dataSource;
    }

    private void checkDatabaseConnection(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(5)) {
                throw new IllegalStateException("База данных не прошла проверку соединения");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось подключиться к PostgreSQL", e);
        }
    }

    private String setting(ServletContext context, Properties properties,
                           String propertyName, String environmentName, String defaultValue) {
        String value = context.getInitParameter(propertyName);
        if (value == null || value.isBlank()) {
            value = properties.getProperty(propertyName);
        }
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentName);
        }
        if (value == null || value.isBlank()) {
            value = System.getProperty(propertyName);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private String passwordSetting(ServletContext context, Properties properties,
                                   String propertyName, String environmentName) {
        String value = context.getInitParameter(propertyName);
        if (value != null) {
            return value;
        }
        if (properties.containsKey(propertyName)) {
            return properties.getProperty(propertyName, "").trim();
        }
        value = System.getenv(environmentName);
        if (value != null) {
            return value;
        }
        return System.getProperty(propertyName);
    }

    private int positiveIntSetting(ServletContext context, Properties properties,
                                   String propertyName, String environmentName, int defaultValue) {
        String value = setting(context, properties, propertyName, environmentName, String.valueOf(defaultValue));
        try {
            int result = Integer.parseInt(value);
            if (result <= 0) {
                throw new NumberFormatException("Значение должно быть больше нуля");
            }
            return result;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Некорректное значение настройки " + propertyName + ": " + value, e);
        }
    }

    private void startMarketScheduler(CoinService coinService, PositionService positionService,
                                      PriceHistory priceHistory, int intervalSeconds) {
        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ceocrypto-market-worker");
            thread.setDaemon(true);
            return thread;
        });

        scheduler.scheduleWithFixedDelay(() -> {
            try {
                coinService.simulateMarket();
                priceHistory.record(coinService.findActive());
                int liquidated = positionService.liquidateExpiredPositions();
                if (liquidated > 0) {
                    LOG.info("Ликвидировано позиций: " + liquidated);
                }
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Ошибка фоновой задачи рынка и ликвидаций", e);
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    private void startAutoMining(BlockService blockService) {
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                if (blockService.countPendingTransfers() > 0) {
                    BlockDto block = blockService.mineBlock();
                    LOG.info("Автомайнинг: блок #" + block.getId() + ", переводов: " + block.getTransfersCount());
                }
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Ошибка автомайнинга", e);
            }
        }, AUTO_MINE_SECONDS, AUTO_MINE_SECONDS, TimeUnit.SECONDS);
    }

    private void shutdownScheduler() {
        if (scheduler == null) {
            return;
        }
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        } finally {
            scheduler = null;
        }
    }
}
