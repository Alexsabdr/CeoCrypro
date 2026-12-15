package servlet;

import dto.ChatMessageDto;
import dto.SessionUser;
import exception.ValidationException;
import model.StoredFile;
import model.Coin;
import service.CoinService;
import service.FileService;
import service.SupportService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@WebServlet("/files")
public class FileServlet extends HttpServlet {

    private FileService fileService;
    private SupportService supportService;
    private CoinService coinService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.fileService = (FileService) config.getServletContext().getAttribute("fileService");
        this.supportService = (SupportService) config.getServletContext().getAttribute("supportService");
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = null;
        String rawId = req.getParameter("id");
        if (rawId != null && !rawId.isBlank()) {
            try {
                id = Long.parseLong(rawId.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Optional<StoredFile> fileOpt = fileService.findById(id);
        if (fileOpt.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        StoredFile file = fileOpt.get();
        boolean isImage = file.getContentType() != null && file.getContentType().startsWith("image/");

        if (!isCoinIcon(file.getId())) {
            HttpSession session = req.getSession(false);
            SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
            if (user == null) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            boolean isOwner = user.getId().equals(file.getOwnerId());
            if (!isOwner && !user.isAdmin() && !isAttachedToUserTicket(req, user, file.getId())) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }

        try {
            Path path = fileService.getFilePath(file);
            if (!Files.exists(path)) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            resp.setHeader("X-Content-Type-Options", "nosniff");
            resp.setContentType(file.getContentType());
            resp.setContentLengthLong(Files.size(path));

            if (!isImage) {
                String encoded = URLEncoder.encode(file.getOriginalName(), StandardCharsets.UTF_8)
                        .replace("+", "%20");
                resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
            }

            Files.copy(path, resp.getOutputStream());
        } catch (ValidationException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private boolean isCoinIcon(Long fileId) {
        for (Coin coin : coinService.findAll()) {
            if (fileId.equals(coin.getIconFileId())) {
                return true;
            }
        }
        return false;
    }

    private boolean isAttachedToUserTicket(HttpServletRequest req, SessionUser user, Long fileId) {
        String rawTicketId = req.getParameter("ticket");
        if (rawTicketId == null || rawTicketId.isBlank()) {
            return false;
        }
        try {
            Long ticketId = Long.parseLong(rawTicketId.trim());
            List<ChatMessageDto> messages = supportService.getMessages(ticketId, user.getId(), user.isAdmin(), null);
            for (ChatMessageDto message : messages) {
                if (fileId.equals(message.getFileId())) {
                    return true;
                }
            }
            return false;
        } catch (NumberFormatException | ValidationException e) {
            return false;
        }
    }
}
