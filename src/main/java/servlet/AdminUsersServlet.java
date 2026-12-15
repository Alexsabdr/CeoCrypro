package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.PageDto;
import dto.SessionUser;
import exception.ValidationException;
import model.User;
import service.AdminService;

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
import java.util.List;
import java.util.Map;

@WebServlet("/admin/users")
public class AdminUsersServlet extends HttpServlet {

    private static final int PAGE_SIZE = 20;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private AdminService adminService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.adminService = (AdminService) config.getServletContext().getAttribute("adminService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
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

        int page = 1;
        String rawPage = req.getParameter("page");
        if (rawPage != null && !rawPage.isBlank()) {
            try {
                page = Math.max(1, Integer.parseInt(rawPage.trim()));
            } catch (NumberFormatException ignored) {
            }
        }

        List<User> users = adminService.getUsers(page, PAGE_SIZE);
        long total = adminService.countUsers();
        int totalPages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);

        req.setAttribute("usersPage", new PageDto<>(users, page, totalPages));
        req.getRequestDispatcher("/jsp/admin/users.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        SessionUser admin = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (admin == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        String action = req.getParameter("action");

        try {
            String rawUserId = req.getParameter("userId");
            if (rawUserId == null || rawUserId.isBlank()) {
                throw new ValidationException("Пользователь не найден");
            }
            Long userId = Long.parseLong(rawUserId.trim());

            if ("block".equals(action)) {
                adminService.setBlocked(admin.getId(), userId, true);
                sendOk(req, resp, session, isJson, "Пользователь заблокирован");
            } else if ("unblock".equals(action)) {
                adminService.setBlocked(admin.getId(), userId, false);
                sendOk(req, resp, session, isJson, "Пользователь разблокирован");
            } else {
                throw new ValidationException("Неизвестное действие");
            }
        } catch (NumberFormatException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Пользователь не найден")));
            } else {
                session.setAttribute("flashError", "Пользователь не найден");
                resp.sendRedirect(req.getContextPath() + "/admin/users");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/admin/users");
            }
        }
    }

    private void sendOk(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                        boolean isJson, String message) throws IOException {
        if (isJson) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", message);
            body.put("redirect", req.getContextPath() + "/admin/users");
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), body);
        } else {
            session.setAttribute("flashMessage", message);
            resp.sendRedirect(req.getContextPath() + "/admin/users");
        }
    }
}
