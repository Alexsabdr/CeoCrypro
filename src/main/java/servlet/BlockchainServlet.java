package servlet;

import dto.BlockDto;
import dto.PageDto;
import service.BlockService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet("/blocks")
public class BlockchainServlet extends HttpServlet {

    private static final int PAGE_SIZE = 20;

    private BlockService blockService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.blockService = (BlockService) config.getServletContext().getAttribute("blockService");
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

        String query = req.getParameter("q");
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            req.setAttribute("searchAddress", q);
            req.setAttribute("addressTransfers", blockService.getAddressTransfers(q));
        }

        int page = 1;
        String rawPage = req.getParameter("page");
        if (rawPage != null && !rawPage.isBlank()) {
            try {
                page = Math.max(1, Integer.parseInt(rawPage.trim()));
            } catch (NumberFormatException ignored) {
            }
        }

        List<BlockDto> blocks = blockService.getBlocks(page, PAGE_SIZE);
        long total = blockService.countBlocks();
        int totalPages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);

        req.setAttribute("blocksPage", new PageDto<>(blocks, page, totalPages));
        req.setAttribute("totalBlocks", total);
        req.setAttribute("pendingTransfers", blockService.countPendingTransfers());
        req.setAttribute("pending", blockService.getPendingTransfers());
        req.setAttribute("difficulty", blockService.getDifficulty());
        req.getRequestDispatcher("/jsp/blocks.jsp").forward(req, resp);
    }
}
