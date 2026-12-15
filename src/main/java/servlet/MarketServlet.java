package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.PriceResponse;
import dto.SessionUser;
import model.Coin;
import service.CoinService;
import service.WatchlistService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@WebServlet("/market")
public class MarketServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CoinService coinService;
    private WatchlistService watchlistService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
        this.watchlistService = (WatchlistService) config.getServletContext().getAttribute("watchlistService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<Coin> coins = coinService.findActive();

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        if (isJson) {
            List<PriceResponse> prices = new ArrayList<>();
            for (Coin coin : coins) {
                prices.add(new PriceResponse(coin.getId(), coin.getPrice().toPlainString()));
            }
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), prices);
            return;
        }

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

        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        Set<Long> watchlist = (user != null) ? watchlistService.getCoinIds(user.getId()) : Collections.emptySet();

        List<Coin> sorted = new ArrayList<>(coins);
        sorted.sort((a, b) -> Boolean.compare(watchlist.contains(b.getId()), watchlist.contains(a.getId())));

        req.setAttribute("coins", sorted);
        req.setAttribute("watchlist", watchlist);
        req.getRequestDispatcher("/jsp/market.jsp").forward(req, resp);
    }
}
