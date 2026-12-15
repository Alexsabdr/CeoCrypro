package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.SessionUser;
import exception.ValidationException;
import model.Transfer;
import model.Wallet;
import service.CoinService;
import service.WalletService;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/wallets/send")
public class TransferServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private WalletService walletService;
    private CoinService coinService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.walletService = (WalletService) config.getServletContext().getAttribute("walletService");
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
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

        List<Wallet> wallets = new ArrayList<>();
        for (Wallet wallet : walletService.getUserWallets(user.getId())) {
            if (wallet.getAmount().signum() > 0) {
                wallets.add(wallet);
            }
        }
        req.setAttribute("wallets", wallets);
        req.setAttribute("selectedCoinId", req.getParameter("coinId"));
        req.setAttribute("myAddress", walletService.getAddress(user.getId()));
        req.setAttribute("startBonus", WalletService.START_BONUS);
        req.getRequestDispatcher("/jsp/send.jsp").forward(req, resp);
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

            Transfer transfer = walletService.transfer(user.getId(), coinId,
                    req.getParameter("address"), req.getParameter("amount"));
            String symbol = coinService.findById(coinId).getSymbol();
            String msg = "Перевод " + transfer.getAmount().stripTrailingZeros().toPlainString() + " " + symbol
                    + " отправлен. Получатель увидит монеты, когда перевод попадёт в блок";

            if (isJson) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", msg);
                body.put("redirect", req.getContextPath() + "/wallets");
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), body);
            } else {
                session.setAttribute("flashMessage", msg);
                resp.sendRedirect(req.getContextPath() + "/wallets");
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
            resp.sendRedirect(req.getContextPath() + "/wallets/send");
        }
    }
}
