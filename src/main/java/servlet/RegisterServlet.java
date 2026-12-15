package servlet;

import dto.RegisterForm;
import dto.RegistrationResult;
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

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.userService = (UserService) config.getServletContext().getAttribute("userService");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        RegisterForm form = RegisterForm.builder()
                .username(req.getParameter("username"))
                .firstName(req.getParameter("firstName"))
                .lastName(req.getParameter("lastName"))
                .email(req.getParameter("email"))
                .password(req.getParameter("password"))
                .passwordRepeat(req.getParameter("passwordRepeat"))
                .build();

        try {
            RegistrationResult result = userService.register(form);
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute("user", result.getUser());
            session.setAttribute("recoveryWords", result.getRecoveryWords());
            resp.sendRedirect(req.getContextPath() + "/register/words");
        } catch (ValidationException e) {
            form.setPassword(null);
            form.setPasswordRepeat(null);
            req.setAttribute("form", form);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/jsp/register.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("user") != null) {
            resp.sendRedirect(req.getContextPath() + "/market");
            return;
        }

        req.getRequestDispatcher("/jsp/register.jsp").forward(req, resp);
    }
}
