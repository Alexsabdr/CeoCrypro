package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ChainCheckResult;
import service.BlockService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/blocks/verify")
public class ChainVerificationServlet extends HttpServlet {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private BlockService blockService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.blockService = (BlockService) config.getServletContext().getAttribute("blockService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ChainCheckResult result = blockService.verifyChain();

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        if (isJson) {
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), result);
            return;
        }

        req.setAttribute("result", result);
        req.getRequestDispatcher("/jsp/verify.jsp").forward(req, resp);
    }
}
