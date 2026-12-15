package servlet;

import dto.SessionUser;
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

@WebServlet("/wallets")
public class WalletServlet extends HttpServlet {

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

        req.setAttribute("wallets", walletService.getUserWallets(user.getId()));
        req.setAttribute("totalValue", walletService.getTotalPortfolioValue(user.getId()));
        req.setAttribute("coins", coinService.findActive());
        req.setAttribute("myAddress", walletService.getAddress(user.getId()));
        req.setAttribute("transfers", walletService.getTransfers(user.getId()));
        req.getRequestDispatcher("/jsp/wallets.jsp").forward(req, resp);
    }
}
