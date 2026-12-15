package servlet;

import model.TicketStatus;
import service.SupportService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/admin/tickets")
public class AdminTicketsServlet extends HttpServlet {

    private SupportService supportService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.supportService = (SupportService) config.getServletContext().getAttribute("supportService");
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

        TicketStatus status = null;
        String rawStatus = req.getParameter("status");
        if (rawStatus != null && !rawStatus.isBlank()) {
            try {
                status = TicketStatus.valueOf(rawStatus.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }

        req.setAttribute("tickets", supportService.getTickets(status));
        req.setAttribute("status", status);
        req.getRequestDispatcher("/jsp/admin/tickets.jsp").forward(req, resp);
    }
}
