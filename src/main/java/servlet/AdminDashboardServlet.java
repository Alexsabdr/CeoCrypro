package servlet;

import service.AdminService;
import service.BlockService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/admin")
public class AdminDashboardServlet extends HttpServlet {

    private AdminService adminService;
    private BlockService blockService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.adminService = (AdminService) config.getServletContext().getAttribute("adminService");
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

        req.setAttribute("stats", adminService.getStats());
        req.setAttribute("pendingTransfers", blockService.countPendingTransfers());
        req.getRequestDispatcher("/jsp/admin/dashboard.jsp").forward(req, resp);
    }
}
