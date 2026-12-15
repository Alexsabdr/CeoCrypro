package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.CoinForm;
import dto.ErrorResponse;
import dto.SessionUser;
import exception.ValidationException;
import model.Coin;
import model.StoredFile;
import service.CoinService;
import service.FileService;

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

@WebServlet("/admin/coins")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class AdminCoinsServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CoinService coinService;
    private FileService fileService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
        this.fileService = (FileService) config.getServletContext().getAttribute("fileService");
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

        req.setAttribute("coins", coinService.findAll());

        String rawEdit = req.getParameter("edit");
        if (rawEdit != null && !rawEdit.isBlank()) {
            try {
                Long editId = Long.parseLong(rawEdit.trim());
                req.setAttribute("editCoin", coinService.findById(editId));
            } catch (NumberFormatException ignored) {
            } catch (ValidationException e) {
                req.setAttribute("error", e.getMessage());
            }
        }

        req.getRequestDispatcher("/jsp/admin/coins.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        String action = req.getParameter("action");

        try {
            if (isMultipart(req)) {
                try {
                    req.getParts();
                } catch (IllegalStateException e) {
                    throw new ValidationException("Иконка слишком большая (максимум 5 МБ)");
                }
            }

            if ("delete".equals(action)) {
                String rawId = req.getParameter("id");
                Long id = (rawId != null && !rawId.isBlank()) ? Long.parseLong(rawId.trim()) : null;
                try {
                    coinService.delete(id);
                } catch (ValidationException e) {
                    throw e;
                } catch (RuntimeException e) {
                    throw new ValidationException("Монета есть в кошельках пользователей, её можно только выключить");
                }
                sendOk(req, resp, session, isJson, "Монета удалена");
                return;
            }

            CoinForm form = CoinForm.builder()
                    .id(req.getParameter("id"))
                    .symbol(req.getParameter("symbol"))
                    .name(req.getParameter("name"))
                    .description(req.getParameter("description"))
                    .price(req.getParameter("price"))
                    .volatility(req.getParameter("volatility"))
                    .active(req.getParameter("active") != null)
                    .build();

            if ("create".equals(action) || "update".equals(action)) {
                StoredFile icon = uploadIcon(req, session);
                try {
                    Long coinId;
                    if ("create".equals(action)) {
                        coinService.create(form);
                        Coin created = findBySymbol(form.getSymbol());
                        coinId = (created != null) ? created.getId() : null;
                    } else {
                        coinService.update(form);
                        coinId = Long.parseLong(form.getId().trim());
                    }
                    if (icon != null && coinId != null) {
                        coinService.updateIcon(coinId, icon.getId());
                    }
                } catch (RuntimeException e) {
                    if (icon != null) {
                        fileService.deleteInternal(icon.getId());
                    }
                    throw e;
                }
                sendOk(req, resp, session, isJson, "create".equals(action) ? "Монета добавлена" : "Монета обновлена");
            } else {
                throw new ValidationException("Неизвестное действие");
            }
        } catch (NumberFormatException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Монета не найдена")));
            } else if (session != null) {
                session.setAttribute("flashError", "Монета не найдена");
                resp.sendRedirect(req.getContextPath() + "/admin/coins");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else if (session != null) {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/admin/coins");
            }
        }
    }

    private StoredFile uploadIcon(HttpServletRequest req, HttpSession session) throws IOException, ServletException {
        if (!isMultipart(req)) {
            return null;
        }
        Part icon = req.getPart("icon");
        if (icon == null || icon.getSize() == 0) {
            return null;
        }
        SessionUser admin = (SessionUser) session.getAttribute("user");
        try (InputStream in = icon.getInputStream()) {
            return fileService.uploadImage(admin.getId(), icon.getSubmittedFileName(),
                    icon.getContentType(), icon.getSize(), in);
        }
    }

    private Coin findBySymbol(String symbol) {
        if (symbol == null) {
            return null;
        }
        for (Coin coin : coinService.findAll()) {
            if (coin.getSymbol().equalsIgnoreCase(symbol.trim())) {
                return coin;
            }
        }
        return null;
    }

    private boolean isMultipart(HttpServletRequest req) {
        String contentType = req.getContentType();
        return contentType != null && contentType.toLowerCase().startsWith("multipart/");
    }

    private void sendOk(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                        boolean isJson, String message) throws IOException {
        if (isJson) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", message);
            body.put("redirect", req.getContextPath() + "/admin/coins");
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), body);
        } else {
            if (session != null) {
                session.setAttribute("flashMessage", message);
            }
            resp.sendRedirect(req.getContextPath() + "/admin/coins");
        }
    }
}
