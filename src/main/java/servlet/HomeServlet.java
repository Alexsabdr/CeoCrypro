package servlet;

import dto.PricePoint;
import dto.SessionUser;
import model.Coin;
import service.AdminService;
import service.CoinService;
import service.WatchlistService;
import util.PriceHistory;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@WebServlet("")
public class HomeServlet extends HttpServlet {

    private CoinService coinService;
    private AdminService adminService;
    private PriceHistory priceHistory;
    private WatchlistService watchlistService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
        this.adminService = (AdminService) config.getServletContext().getAttribute("adminService");
        this.priceHistory = (PriceHistory) config.getServletContext().getAttribute("priceHistory");
        this.watchlistService = (WatchlistService) config.getServletContext().getAttribute("watchlistService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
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
        }

        List<Coin> coins = coinService.findActive();

        List<Coin> tradable = new ArrayList<>();
        for (Coin coin : coins) {
            if (!"USDT".equalsIgnoreCase(coin.getSymbol())) {
                tradable.add(coin);
            }
        }

        Map<Long, BigDecimal> changes = new HashMap<>();
        Coin trending = null;
        BigDecimal trendingMove = BigDecimal.valueOf(-1);
        for (Coin coin : tradable) {
            BigDecimal change = changePercent(priceHistory.get(coin.getId()), coin.getPrice());
            changes.put(coin.getId(), change);
            if (change.abs().compareTo(trendingMove) > 0) {
                trendingMove = change.abs();
                trending = coin;
            }
        }

        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (user != null) {
            Set<Long> watchlist = watchlistService.getCoinIds(user.getId());
            List<Coin> favorites = new ArrayList<>();
            for (Coin coin : tradable) {
                if (watchlist.contains(coin.getId())) {
                    favorites.add(coin);
                }
            }
            req.setAttribute("favorites", favorites);
        }

        req.setAttribute("coins", tradable);
        req.setAttribute("changes", changes);
        req.setAttribute("trending", trending);
        req.setAttribute("stats", adminService.getStats());
        req.getRequestDispatcher("/jsp/index.jsp").forward(req, resp);
    }

    private BigDecimal changePercent(List<PricePoint> history, BigDecimal current) {
        if (history.isEmpty() || current == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal first = history.get(0).price();
        if (first.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(first)
                .multiply(BigDecimal.valueOf(100))
                .divide(first, 2, RoundingMode.HALF_UP);
    }
}
