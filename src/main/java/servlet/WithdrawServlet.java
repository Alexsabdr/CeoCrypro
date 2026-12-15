package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.SessionUser;
import exception.ValidationException;
import model.Coin;
import model.Wallet;
import service.CoinService;
import service.WalletService;
import util.PaymentMethod;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/wallets/withdraw")
public class WithdrawServlet extends HttpServlet {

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

        BigDecimal usdtBalance = BigDecimal.ZERO;
        for (Wallet wallet : walletService.getUserWallets(user.getId())) {
            if ("USDT".equalsIgnoreCase(wallet.getCoin().getSymbol())) {
                usdtBalance = wallet.getAmount();
            }
        }
        req.setAttribute("usdtBalance", usdtBalance);
        req.setAttribute("withdrawable", usdtBalance.subtract(WalletService.START_BONUS).max(BigDecimal.ZERO));
        req.setAttribute("startBonus", WalletService.START_BONUS);
        req.getRequestDispatcher("/jsp/withdraw.jsp").forward(req, resp);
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
            Coin usdt = findUsdt();
            if (usdt == null) {
                throw new ValidationException("Монета не найдена");
            }
            String amount = req.getParameter("amount");

            String target = PaymentMethod.checkCardForWithdraw(req.getParameter("cardNumber"));
            walletService.withdraw(user.getId(), usdt.getId(), amount);
            String done = "Средства выведены: " + target;

            if (isJson) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", done);
                body.put("redirect", req.getContextPath() + "/wallets");
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), body);
            } else {
                session.setAttribute("flashMessage", done);
                resp.sendRedirect(req.getContextPath() + "/wallets");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/wallets/withdraw");
            }
        }
    }

    private Coin findUsdt() {
        for (Coin coin : coinService.findAll()) {
            if ("USDT".equalsIgnoreCase(coin.getSymbol())) {
                return coin;
            }
        }
        return null;
    }
}
