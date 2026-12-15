package servlet;

import dto.SessionUser;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@WebServlet("/register/words")
public class RecoveryWordsServlet extends HttpServlet {

    private static final int CHECK_COUNT = 3;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        List<String> words = getWords(session);
        if (words == null) {
            resp.sendRedirect(req.getContextPath() + "/market");
            return;
        }

        if ("check".equals(req.getParameter("step"))) {
            req.setAttribute("checkPositions", getCheckPositions(session, words.size()));
            req.setAttribute("step", "check");
        } else {
            req.setAttribute("words", words);
        }
        req.getRequestDispatcher("/jsp/register-words.jsp").forward(req, resp);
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

        List<String> words = getWords(session);
        if (words == null) {
            resp.sendRedirect(req.getContextPath() + "/market");
            return;
        }

        List<Integer> positions = getCheckPositions(session, words.size());
        boolean correct = true;
        for (int i = 0; i < positions.size(); i++) {
            String answer = req.getParameter("word" + i);
            String expected = words.get(positions.get(i));
            if (answer == null || !expected.equals(answer.trim().toLowerCase())) {
                correct = false;
            }
        }

        if (!correct) {
            req.setAttribute("error", "Слова не совпадают. Проверьте, как вы записали фразу");
            req.setAttribute("checkPositions", positions);
            req.setAttribute("step", "check");
            req.getRequestDispatcher("/jsp/register-words.jsp").forward(req, resp);
            return;
        }

        session.removeAttribute("recoveryWords");
        session.removeAttribute("recoveryCheck");
        session.setAttribute("flashMessage", "Фраза сохранена. Если забудете пароль, восстановите его по ней");
        resp.sendRedirect(req.getContextPath() + "/market");
    }

    @SuppressWarnings("unchecked")
    private List<String> getWords(HttpSession session) {
        return (List<String>) session.getAttribute("recoveryWords");
    }

    @SuppressWarnings("unchecked")
    private List<Integer> getCheckPositions(HttpSession session, int wordsCount) {
        List<Integer> positions = (List<Integer>) session.getAttribute("recoveryCheck");
        if (positions == null) {
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < wordsCount; i++) {
                all.add(i);
            }
            Collections.shuffle(all);
            positions = new ArrayList<>(all.subList(0, CHECK_COUNT));
            Collections.sort(positions);
            session.setAttribute("recoveryCheck", positions);
        }
        return positions;
    }
}
