package servlet;

import dto.SessionUser;
import exception.ValidationException;
import service.UserService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.userService = (UserService) config.getServletContext().getAttribute("userService");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            SessionUser user = userService.login(email, password);
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute("user", user);

            String target = (String) session.getAttribute("redirectAfterLogin");
            session.removeAttribute("redirectAfterLogin");

            if (target != null && target.startsWith(req.getContextPath() + "/") && !target.startsWith("//")) {
                resp.sendRedirect(target);
            } else if (user.isAdmin()) {
                resp.sendRedirect(req.getContextPath() + "/admin");
            } else {
                resp.sendRedirect(req.getContextPath() + "/market");
            }
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("email", email);
            req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("user") != null) {
            resp.sendRedirect(req.getContextPath() + "/market");
            return;
        }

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

        if ("true".equals(req.getParameter("blocked"))) {
            req.setAttribute("error", "Аккаунт заблокирован");
        }

        req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
    }
}
