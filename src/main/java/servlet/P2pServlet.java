package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.P2pOfferDto;
import dto.PageDto;
import dto.SessionUser;
import exception.ValidationException;
import model.Coin;
import model.P2pOffer;
import model.TradeSide;
import model.Wallet;
import service.CoinService;
import service.P2pService;
import service.WalletService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/p2p")
public class P2pServlet extends HttpServlet {

    private static final int PAGE_SIZE = 20;

    private static final int MAX_PRICE_DEVIATION_PERCENT = 10;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private P2pService p2pService;
    private CoinService coinService;
    private WalletService walletService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.p2pService = (P2pService) config.getServletContext().getAttribute("p2pService");
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
        this.walletService = (WalletService) config.getServletContext().getAttribute("walletService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Object message = session.getAttribute("flashMessage");
        if (message != null) {
            req.setAttribute("message", message);
            session.removeAttribute("flashMessage");
        }
        Object error = session.getAttribute("flashError");
        if (error != null) {
            req.setAttribute("error", error);
            session.removeAttribute("flashError");
        }

        int page = 1;
        String rawPage = req.getParameter("page");
        if (rawPage != null && !rawPage.isBlank()) {
            try {
                page = Math.max(1, Integer.parseInt(rawPage.trim()));
            } catch (NumberFormatException ignored) {
            }
        }

        Long coinId = null;
        String rawCoinId = req.getParameter("coinId");
        if (rawCoinId != null && !rawCoinId.isBlank()) {
            try {
                coinId = Long.parseLong(rawCoinId.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        TradeSide side = null;
        String rawSide = req.getParameter("side");
        if (rawSide != null && !rawSide.isBlank()) {
            try {
                side = TradeSide.valueOf(rawSide.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }

        List<P2pOfferDto> offers = p2pService.getOpenOffers(user.getId(), coinId, side, page, PAGE_SIZE);
        long total = p2pService.countOpenOffers(coinId, side);
        int totalPages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        List<P2pOffer> myOffers = p2pService.getUserOffers(user.getId(), 1, PAGE_SIZE);

        req.setAttribute("offersPage", new PageDto<>(offers, page, totalPages));
        req.setAttribute("myOffers", myOffers);
        req.setAttribute("coins", coinService.findActive());
        req.setAttribute("coinId", coinId);
        req.setAttribute("side", side);
        req.setAttribute("maxPriceDeviation", MAX_PRICE_DEVIATION_PERCENT);

        Map<Long, BigDecimal> balances = new HashMap<>();
        BigDecimal usdtBalance = BigDecimal.ZERO;
        for (Wallet wallet : walletService.getUserWallets(user.getId())) {
            balances.put(wallet.getCoinId(), wallet.getAmount());
            if (wallet.getCoin() != null && "USDT".equals(wallet.getCoin().getSymbol())) {
                usdtBalance = wallet.getAmount();
            }
        }
        req.setAttribute("balances", balances);
        req.setAttribute("usdtBalance", usdtBalance);

        req.getRequestDispatcher("/jsp/p2p.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        String action = req.getParameter("action");

        try {
            if ("create".equals(action)) {
                String rawCoinId = req.getParameter("coinId");
                String rawSide = req.getParameter("side");
                String rawAmount = req.getParameter("amount");
                String rawPrice = req.getParameter("price");
                if (rawCoinId == null || rawCoinId.isBlank() || rawSide == null || rawSide.isBlank()
                        || rawAmount == null || rawAmount.isBlank() || rawPrice == null || rawPrice.isBlank()) {
                    throw new ValidationException("Заполните все поля");
                }

                Long coinId = Long.parseLong(rawCoinId.trim());
                TradeSide side = TradeSide.valueOf(rawSide.trim().toUpperCase());
                BigDecimal amount;
                try {
                    amount = new BigDecimal(rawAmount.trim().replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new ValidationException("Поле «Количество» должно быть числом");
                }
                BigDecimal price;
                try {
                    price = new BigDecimal(rawPrice.trim().replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new ValidationException("Поле «Цена» должно быть числом");
                }

                Coin coin = coinService.findById(coinId);
                checkPriceCorridor(price, coin);

                p2pService.createOffer(user.getId(), coinId, side, amount, price);
                sendOk(req, resp, session, isJson, "Объявление создано");
            } else if ("accept".equals(action)) {
                String rawOfferId = req.getParameter("offerId");
                if (rawOfferId == null || rawOfferId.isBlank()) {
                    throw new ValidationException("Оффер не найден");
                }
                p2pService.acceptOffer(user.getId(), Long.parseLong(rawOfferId.trim()));
                sendOk(req, resp, session, isJson, "Сделка совершена");
            } else if ("cancel".equals(action)) {
                String rawOfferId = req.getParameter("offerId");
                if (rawOfferId == null || rawOfferId.isBlank()) {
                    throw new ValidationException("Оффер не найден");
                }
                p2pService.cancelOffer(user.getId(), Long.parseLong(rawOfferId.trim()));
                sendOk(req, resp, session, isJson, "Объявление отменено");
            } else {
                throw new ValidationException("Неизвестное действие");
            }
        } catch (IllegalArgumentException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Заполните все поля")));
            } else {
                session.setAttribute("flashError", "Заполните все поля");
                resp.sendRedirect(req.getContextPath() + "/p2p");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/p2p");
            }
        }
    }

    private void checkPriceCorridor(BigDecimal price, Coin coin) {
        BigDecimal market = coin.getPrice();
        BigDecimal deviation = BigDecimal.valueOf(MAX_PRICE_DEVIATION_PERCENT).divide(HUNDRED);

        BigDecimal min = market.multiply(BigDecimal.ONE.subtract(deviation)).setScale(8, RoundingMode.HALF_UP);
        BigDecimal max = market.multiply(BigDecimal.ONE.add(deviation)).setScale(8, RoundingMode.HALF_UP);

        if (price.compareTo(min) < 0 || price.compareTo(max) > 0) {
            throw new ValidationException("Цена " + coin.getSymbol() + " должна быть от " + plain(min) + " до " + plain(max)
                    + " USDT (рыночная " + plain(market) + " ±" + MAX_PRICE_DEVIATION_PERCENT + "%)");
        }
    }

    private String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private void sendOk(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                        boolean isJson, String message) throws IOException {
        if (isJson) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", message);
            body.put("redirect", req.getContextPath() + "/p2p");
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), body);
        } else {
            session.setAttribute("flashMessage", message);
            resp.sendRedirect(req.getContextPath() + "/p2p");
        }
    }
}
