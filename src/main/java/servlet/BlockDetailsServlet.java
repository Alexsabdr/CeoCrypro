package servlet;

import dto.BlockDto;
import service.BlockService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;

@WebServlet("/blocks/details")
public class BlockDetailsServlet extends HttpServlet {

    private BlockService blockService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.blockService = (BlockService) config.getServletContext().getAttribute("blockService");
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
        String hash = req.getParameter("hash");

        Optional<BlockDto> block = Optional.empty();
        if (id != null) {
            block = blockService.findById(id);
        } else if (hash != null && !hash.isBlank()) {
            block = blockService.findByHash(hash.trim().toLowerCase());
        }

        if (block.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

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

        req.setAttribute("block", block.get());
        req.setAttribute("transfers", blockService.getBlockTransfers(block.get().getId()));
        req.getRequestDispatcher("/jsp/block-details.jsp").forward(req, resp);
    }
}
