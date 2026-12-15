package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.Candle;
import dto.PricePoint;
import util.PriceHistory;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@WebServlet("/prices/history")
public class PriceHistoryServlet extends HttpServlet {

    private static final Set<Long> ALLOWED_INTERVALS = Set.of(60L, 300L);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private PriceHistory priceHistory;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.priceHistory = (PriceHistory) config.getServletContext().getAttribute("priceHistory");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        Long coinId;
        try {
            coinId = Long.parseLong(req.getParameter("coinId").trim());
        } catch (NullPointerException | NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Не указана монета")));
            return;
        }

        String rawInterval = req.getParameter("interval");
        if (rawInterval == null || rawInterval.isBlank()) {
            List<PricePoint> points = priceHistory.get(coinId);
            objectMapper.writeValue(resp.getWriter(), points);
            return;
        }

        long interval;
        try {
            interval = Long.parseLong(rawInterval.trim());
        } catch (NumberFormatException e) {
            interval = -1;
        }
        if (!ALLOWED_INTERVALS.contains(interval)) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Интервал свечи: 60 или 300 секунд")));
            return;
        }

        List<Candle> candles = priceHistory.candles(coinId, interval * 1000);
        objectMapper.writeValue(resp.getWriter(), candles);
    }
}
