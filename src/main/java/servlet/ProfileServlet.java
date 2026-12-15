package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.SessionUser;
import exception.ValidationException;
import model.StoredFile;
import service.FileService;
import service.ProfileService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/profile")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class ProfileServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ProfileService profileService;
    private FileService fileService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.profileService = (ProfileService) config.getServletContext().getAttribute("profileService");
        this.fileService = (FileService) config.getServletContext().getAttribute("fileService");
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

        req.setAttribute("profile", profileService.getUser(user.getId()));
        req.setAttribute("portfolio", profileService.getPortfolio(user.getId()));
        req.getRequestDispatcher("/jsp/profile.jsp").forward(req, resp);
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

        String contentType = req.getContentType();
        boolean isMultipart = contentType != null && contentType.toLowerCase().startsWith("multipart/");

        try {
            if (isMultipart) {
                try {
                    req.getParts();
                } catch (IllegalStateException e) {
                    throw new ValidationException("Аватар слишком большой (максимум 5 МБ)");
                }
            }

            profileService.updateProfile(user.getId(), req.getParameter("firstName"), req.getParameter("lastName"));

            if (isMultipart) {
                Part avatar = req.getPart("avatar");
                if (avatar != null && avatar.getSize() > 0) {
                    try (InputStream in = avatar.getInputStream()) {
                        StoredFile file = fileService.uploadImage(user.getId(), avatar.getSubmittedFileName(),
                                avatar.getContentType(), avatar.getSize(), in);
                        profileService.updateAvatar(user.getId(), file.getId());
                        user.setAvatarFileId(file.getId());
                        session.setAttribute("user", user);
                    }
                }
            }

            if (isJson) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", "Профиль обновлён");
                body.put("redirect", req.getContextPath() + "/profile");
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), body);
            } else {
                session.setAttribute("flashMessage", "Профиль обновлён");
                resp.sendRedirect(req.getContextPath() + "/profile");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/profile");
            }
        }
    }
}
