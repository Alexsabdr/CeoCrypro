package filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.SessionUser;
import service.UserService;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Collections;

@WebFilter({
        "/profile",
        "/wallets",
        "/wallets/deposit",
        "/wallets/withdraw",
        "/wallets/send",
        "/trade",
        "/positions",
        "/p2p",
        "/support",
        "/support/ticket"
})
public class AuthFilter implements Filter {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private UserService userService;

    @Override
    public void init(FilterConfig filterConfig) {
        this.userService = (UserService) filterConfig.getServletContext().getAttribute("userService");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        SessionUser user = (session == null) ? null : (SessionUser) session.getAttribute("user");

        if (user == null) {
            if (wantsJson(req)) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Нужен вход")));
            } else {
                if ("GET".equals(req.getMethod())) {
                    String target = req.getRequestURI();
                    if (req.getQueryString() != null) {
                        target += "?" + req.getQueryString();
                    }
                    req.getSession().setAttribute("redirectAfterLogin", target);
                }
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        if (userService != null && userService.isBlocked(user.getId())) {
            session.invalidate();
            if (wantsJson(req)) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Аккаунт заблокирован")));
            } else {
                resp.sendRedirect(req.getContextPath() + "/login?blocked=true");
            }
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean wantsJson(HttpServletRequest req) {
        String accept = req.getHeader("Accept");
        return "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));
    }
}
