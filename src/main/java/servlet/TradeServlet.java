package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.PageDto;
import dto.SessionUser;
import dto.TradeDto;
import exception.ValidationException;
import model.Coin;
import model.Trade;
import model.TradeSide;
import model.Wallet;
import service.CoinService;
import service.TradeService;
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
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/trade")
public class TradeServlet extends HttpServlet {

    private static final int PAGE_SIZE = 10;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private TradeService tradeService;
    private CoinService coinService;
    private WalletService walletService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.tradeService = (TradeService) config.getServletContext().getAttribute("tradeService");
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

        Long selectedCoinId = null;
        String rawCoinId = req.getParameter("coinId");
        if (rawCoinId != null && !rawCoinId.isBlank()) {
            try {
                selectedCoinId = Long.parseLong(rawCoinId.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        List<Trade> trades = tradeService.getUserTrades(user.getId(), page, PAGE_SIZE);
        long total = tradeService.countUserTrades(user.getId());
        int totalPages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);

        req.setAttribute("coins", coinService.findActive());
        req.setAttribute("selectedCoinId", selectedCoinId);
        List<Wallet> wallets = walletService.getUserWallets(user.getId());
        Map<Long, BigDecimal> balances = new HashMap<>();
        BigDecimal usdtBalance = BigDecimal.ZERO;
        for (Wallet wallet : wallets) {
            balances.put(wallet.getCoinId(), wallet.getAmount());
            if ("USDT".equalsIgnoreCase(wallet.getCoin().getSymbol())) {
                usdtBalance = wallet.getAmount();
            }
        }
        req.setAttribute("wallets", wallets);
        req.setAttribute("balances", balances);
        req.setAttribute("usdtBalance", usdtBalance);
        req.setAttribute("tradesPage", new PageDto<>(trades, page, totalPages));
        req.getRequestDispatcher("/jsp/trade.jsp").forward(req, resp);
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

        try {
            String rawCoinId = req.getParameter("coinId");
            String rawSide = req.getParameter("side");
            if (rawCoinId == null || rawCoinId.isBlank() || rawSide == null || rawSide.isBlank()) {
                throw new ValidationException("Заполните все поля");
            }

            Long coinId = Long.parseLong(rawCoinId.trim());
            TradeSide side = TradeSide.valueOf(rawSide.trim().toUpperCase());
            String amount = req.getParameter("amount");
            if ("1".equals(req.getParameter("max"))) {
                amount = maxAmount(user.getId(), coinId, side).toPlainString();
            }

            Trade trade = tradeService.executeTrade(user.getId(), coinId, side, amount);
            Coin coin = coinService.findById(coinId);

            TradeDto dto = TradeDto.builder()
                    .id(trade.getId())
                    .coinSymbol(coin.getSymbol())
                    .side(trade.getSide())
                    .amount(trade.getAmount())
                    .price(trade.getPrice())
                    .total(trade.getAmount().multiply(trade.getPrice())
                            .setScale(8, side == TradeSide.BUY ? RoundingMode.UP : RoundingMode.DOWN))
                    .createdAt(new Date(trade.getCreatedAt()))
                    .build();

            String verb = (side == TradeSide.BUY) ? "куплено" : "продано";
            String msg = "Успешно " + verb + ": " + trade.getAmount().stripTrailingZeros().toPlainString() + " " + coin.getSymbol();

            if (isJson) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", msg);
                body.put("redirect", req.getContextPath() + "/trade?coinId=" + coinId);
                body.put("data", dto);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), body);
            } else {
                session.setAttribute("flashMessage", msg);
                resp.sendRedirect(req.getContextPath() + "/trade?coinId=" + coinId);
            }
        } catch (IllegalArgumentException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Заполните все поля")));
            } else {
                session.setAttribute("flashError", "Заполните все поля");
                resp.sendRedirect(req.getContextPath() + "/trade");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/trade");
            }
        }
    }

    private BigDecimal maxAmount(Long userId, Long coinId, TradeSide side) {
        BigDecimal usdt = BigDecimal.ZERO;
        BigDecimal coinBalance = BigDecimal.ZERO;
        for (Wallet wallet : walletService.getUserWallets(userId)) {
            if ("USDT".equalsIgnoreCase(wallet.getCoin().getSymbol())) {
                usdt = wallet.getAmount();
            }
            if (wallet.getCoinId().equals(coinId)) {
                coinBalance = wallet.getAmount();
            }
        }
        if (side == TradeSide.SELL) {
            return coinBalance;
        }
        BigDecimal price = coinService.findById(coinId).getPrice();
        return usdt.divide(price, 8, RoundingMode.DOWN);
    }
}
