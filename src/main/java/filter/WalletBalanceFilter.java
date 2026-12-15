package filter;

import dto.SessionUser;
import model.Wallet;
import service.WalletService;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter({
        "",
        "/market",
        "/trade",
        "/wallets",
        "/wallets/deposit",
        "/wallets/withdraw",
        "/wallets/send",
        "/positions",
        "/profile",
        "/p2p",
        "/blocks",
        "/blocks/details",
        "/blocks/verify",
        "/support",
        "/support/ticket",
        "/admin",
        "/admin/coins",
        "/admin/users",
        "/admin/tickets"
})
public class WalletBalanceFilter implements Filter {

    private WalletService walletService;

    @Override
    public void init(FilterConfig filterConfig) {
        this.walletService = (WalletService) filterConfig.getServletContext()
                .getAttribute("walletService");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpSession session = req.getSession(false);
        SessionUser user = (session == null) ? null : (SessionUser) session.getAttribute("user");

        if (user != null && "GET".equals(req.getMethod()) && walletService != null) {
            for (Wallet wallet : walletService.getUserWallets(user.getId())) {
                if (wallet.getCoin() != null && "USDT".equals(wallet.getCoin().getSymbol())) {
                    req.setAttribute("navUsdtAvailable", wallet.getAmount());
                    break;
                }
            }
        }

        chain.doFilter(request, response);
    }
}
