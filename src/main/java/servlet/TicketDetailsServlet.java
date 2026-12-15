package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ChatMessageDto;
import dto.ErrorResponse;
import dto.SessionUser;
import dto.TicketDto;
import exception.ValidationException;
import model.StoredFile;
import service.FileService;
import service.SupportService;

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
import java.util.List;
import java.util.Map;

@WebServlet("/support/ticket")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024)
public class TicketDetailsServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private SupportService supportService;
    private FileService fileService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.supportService = (SupportService) config.getServletContext().getAttribute("supportService");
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

        Long ticketId = null;
        String rawId = req.getParameter("id");
        if (rawId != null && !rawId.isBlank()) {
            try {
                ticketId = Long.parseLong(rawId.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        if (ticketId == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        try {
            if (isJson) {
                Long after = null;
                String rawAfter = req.getParameter("after");
                if (rawAfter != null && !rawAfter.isBlank()) {
                    try {
                        after = Long.parseLong(rawAfter.trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
                List<ChatMessageDto> messages = supportService.getMessages(ticketId, user.getId(), user.isAdmin(), after);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), messages);
                return;
            }

            TicketDto ticket = supportService.getTicket(ticketId, user.getId(), user.isAdmin());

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

            req.setAttribute("ticket", ticket);
            req.setAttribute("messages", supportService.getMessages(ticketId, user.getId(), user.isAdmin(), null));
            req.getRequestDispatcher("/jsp/ticket.jsp").forward(req, resp);
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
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

        if (isMultipart(req)) {
            try {
                req.getParts();
            } catch (IllegalStateException e) {
                sendError(req, resp, session, isJson, "Файл слишком большой (максимум 10 МБ)", "/support");
                return;
            }
        }

        Long ticketId = null;
        String rawId = req.getParameter("id");
        if (rawId != null && !rawId.isBlank()) {
            try {
                ticketId = Long.parseLong(rawId.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        String back = (ticketId == null) ? "/support" : "/support/ticket?id=" + ticketId;

        try {
            if (ticketId == null) {
                throw new ValidationException("Обращение не найдено");
            }

            String action = req.getParameter("action");

            if ("close".equals(action)) {
                supportService.closeTicket(ticketId, user.getId(), user.isAdmin());
                if (isJson) {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("message", "Обращение закрыто");
                    body.put("redirect", req.getContextPath() + back);
                    resp.setContentType("application/json;charset=UTF-8");
                    objectMapper.writeValue(resp.getWriter(), body);
                } else {
                    session.setAttribute("flashMessage", "Обращение закрыто");
                    resp.sendRedirect(req.getContextPath() + back);
                }
            } else if ("send".equals(action)) {
                Long fileId = null;

                if (isMultipart(req)) {
                    Part attachment = req.getPart("file");
                    if (attachment != null && attachment.getSize() > 0) {
                        try (InputStream in = attachment.getInputStream()) {
                            StoredFile file = fileService.uploadAttachment(user.getId(), attachment.getSubmittedFileName(),
                                    attachment.getContentType(), attachment.getSize(), in);
                            fileId = file.getId();
                        }
                    }
                }

                ChatMessageDto message;
                try {
                    message = supportService.sendMessage(ticketId, user.getId(), user.isAdmin(),
                            req.getParameter("text"), fileId);
                } catch (ValidationException e) {
                    if (fileId != null) {
                        fileService.deleteInternal(fileId);
                    }
                    throw e;
                }

                if (isJson) {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("message", "Сообщение отправлено");
                    body.put("redirect", req.getContextPath() + back);
                    body.put("data", message);
                    resp.setContentType("application/json;charset=UTF-8");
                    objectMapper.writeValue(resp.getWriter(), body);
                } else {
                    session.setAttribute("flashMessage", "Сообщение отправлено");
                    resp.sendRedirect(req.getContextPath() + back);
                }
            } else {
                throw new ValidationException("Неизвестное действие");
            }
        } catch (ValidationException e) {
            sendError(req, resp, session, isJson, e.getMessage(), back);
        }
    }

    private boolean isMultipart(HttpServletRequest req) {
        String contentType = req.getContentType();
        return contentType != null && contentType.toLowerCase().startsWith("multipart/");
    }

    private void sendError(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                           boolean isJson, String message, String back) throws IOException {
        if (isJson) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(message)));
        } else {
            session.setAttribute("flashError", message);
            resp.sendRedirect(req.getContextPath() + back);
        }
    }
}
