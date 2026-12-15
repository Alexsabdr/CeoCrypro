package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.SessionUser;
import dto.WatchlistResponse;
import exception.ValidationException;
import service.WatchlistService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/watchlist")
public class WatchlistServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private WatchlistService watchlistService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.watchlistService = (WatchlistService) config.getServletContext().getAttribute("watchlistService");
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
            if (rawCoinId == null || rawCoinId.isBlank()) {
                throw new ValidationException("Выберите монету");
            }
            Long coinId = Long.parseLong(rawCoinId.trim());

            WatchlistResponse result = watchlistService.toggle(user.getId(), coinId);
            String msg = result.isInWatchlist() ? "Добавлено в избранное" : "Убрано из избранного";

            if (isJson) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", msg);
                body.put("data", result);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), body);
            } else {
                session.setAttribute("flashMessage", msg);
                resp.sendRedirect(req.getContextPath() + "/market");
            }
        } catch (NumberFormatException e) {
            sendError(req, resp, session, isJson, "Монета не найдена");
        } catch (ValidationException e) {
            sendError(req, resp, session, isJson, e.getMessage());
        }
    }

    private void sendError(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                           boolean isJson, String message) throws IOException {
        if (isJson) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(message)));
        } else {
            session.setAttribute("flashError", message);
            resp.sendRedirect(req.getContextPath() + "/market");
        }
    }
}
