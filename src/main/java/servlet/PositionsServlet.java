package servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import dto.ErrorResponse;
import dto.PageDto;
import dto.PositionDto;
import dto.PositionPnlResponse;
import dto.SessionUser;
import exception.ValidationException;
import model.Position;
import model.PositionSide;
import model.PositionStatus;
import service.CoinService;
import service.PositionService;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/positions")
public class PositionsServlet extends HttpServlet {

    private static final int PAGE_SIZE = 10;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private PositionService positionService;
    private CoinService coinService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        this.positionService = (PositionService) config.getServletContext().getAttribute("positionService");
        this.coinService = (CoinService) config.getServletContext().getAttribute("coinService");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        SessionUser user = (session != null) ? (SessionUser) session.getAttribute("user") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        List<Position> open = positionService.getOpenPositions(user.getId());

        String accept = req.getHeader("Accept");
        boolean isJson = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));

        if (isJson) {
            List<PositionPnlResponse> pnlList = new ArrayList<>();
            for (Position position : open) {
                BigDecimal pnl = positionService.calculatePnl(position, position.getCoin().getPrice());
                BigDecimal pct = pnl.multiply(BigDecimal.valueOf(100)).divide(position.getMargin(), 2, RoundingMode.HALF_UP);
                pnlList.add(new PositionPnlResponse(
                        position.getId(),
                        pnl.toPlainString(),
                        pct.toPlainString(),
                        positionService.calculateLiquidationPrice(position).toPlainString(),
                        position.getStatus()));
            }
            resp.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(resp.getWriter(), pnlList);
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

        int page = 1;
        String rawPage = req.getParameter("page");
        if (rawPage != null && !rawPage.isBlank()) {
            try {
                page = Math.max(1, Integer.parseInt(rawPage.trim()));
            } catch (NumberFormatException ignored) {
            }
        }

        List<PositionDto> openDtos = new ArrayList<>();
        for (Position position : open) {
            openDtos.add(toDto(position));
        }

        List<Position> closed = positionService.getClosedPositions(user.getId(), page, PAGE_SIZE);
        long totalClosed = positionService.countClosedPositions(user.getId());
        int totalPages = (int) Math.max(1, (totalClosed + PAGE_SIZE - 1) / PAGE_SIZE);

        req.setAttribute("openPositions", openDtos);
        req.setAttribute("closedPage", new PageDto<>(closed, page, totalPages));
        req.setAttribute("coins", coinService.findActive());
        req.getRequestDispatcher("/jsp/positions.jsp").forward(req, resp);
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

        String action = req.getParameter("action");

        try {
            if ("open".equals(action)) {
                String rawCoinId = req.getParameter("coinId");
                String rawSide = req.getParameter("side");
                String rawMargin = req.getParameter("margin");
                String rawLeverage = req.getParameter("leverage");

                if (rawCoinId == null || rawCoinId.isBlank() || rawSide == null || rawSide.isBlank()
                        || rawMargin == null || rawMargin.isBlank() || rawLeverage == null || rawLeverage.isBlank()) {
                    throw new ValidationException("Заполните все поля");
                }

                Long coinId = Long.parseLong(rawCoinId.trim());
                PositionSide side = PositionSide.valueOf(rawSide.trim().toUpperCase());
                BigDecimal margin;
                try {
                    margin = new BigDecimal(rawMargin.trim().replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new ValidationException("Поле «Маржа» должно быть числом");
                }
                int leverage;
                try {
                    leverage = Integer.parseInt(rawLeverage.trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Поле «Плечо» должно быть целым числом");
                }

                Position position = positionService.openPosition(user.getId(), coinId, side, margin, leverage);
                PositionDto dto = toDto(position);

                if (isJson) {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("message", "Позиция открыта");
                    body.put("redirect", req.getContextPath() + "/positions");
                    body.put("data", dto);
                    resp.setContentType("application/json;charset=UTF-8");
                    objectMapper.writeValue(resp.getWriter(), body);
                } else {
                    session.setAttribute("flashMessage", "Позиция открыта");
                    resp.sendRedirect(req.getContextPath() + "/positions");
                }
            } else if ("close".equals(action)) {
                String rawPositionId = req.getParameter("positionId");
                if (rawPositionId == null || rawPositionId.isBlank()) {
                    throw new ValidationException("Позиция не найдена");
                }
                Long positionId = Long.parseLong(rawPositionId.trim());

                Position position = positionService.closePosition(user.getId(), positionId);
                PositionDto dto = toDto(position);
                String msg = (position.getStatus() == PositionStatus.CLOSED) ? "Позиция закрыта" : "Позиция ликвидирована";

                if (isJson) {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("message", msg);
                    body.put("redirect", req.getContextPath() + "/positions");
                    body.put("data", dto);
                    resp.setContentType("application/json;charset=UTF-8");
                    objectMapper.writeValue(resp.getWriter(), body);
                } else {
                    session.setAttribute("flashMessage", msg);
                    resp.sendRedirect(req.getContextPath() + "/positions");
                }
            } else {
                throw new ValidationException("Неизвестное действие");
            }
        } catch (IllegalArgumentException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList("Заполните все поля")));
            } else {
                session.setAttribute("flashError", "Заполните все поля");
                resp.sendRedirect(req.getContextPath() + "/positions");
            }
        } catch (ValidationException e) {
            if (isJson) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.setContentType("application/json;charset=UTF-8");
                objectMapper.writeValue(resp.getWriter(), new ErrorResponse(Collections.singletonList(e.getMessage())));
            } else {
                session.setAttribute("flashError", e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/positions");
            }
        }
    }

    private PositionDto toDto(Position position) {
        BigDecimal currentPrice = (position.getClosePrice() != null) ? position.getClosePrice() : position.getCoin().getPrice();
        BigDecimal pnl;
        BigDecimal pnlPercent;
        if (position.getStatus() == PositionStatus.LIQUIDATED) {
            pnl = position.getMargin().negate();
            pnlPercent = BigDecimal.valueOf(-100).setScale(2);
        } else {
            pnl = positionService.calculatePnl(position, currentPrice);
            pnlPercent = pnl.multiply(BigDecimal.valueOf(100)).divide(position.getMargin(), 2, RoundingMode.HALF_UP);
        }

        return PositionDto.builder()
                .id(position.getId())
                .coinSymbol(position.getCoin().getSymbol())
                .side(position.getSide())
                .leverage(position.getLeverage())
                .margin(position.getMargin())
                .entryPrice(position.getEntryPrice())
                .currentPrice(currentPrice)
                .amount(position.getMargin()
                        .multiply(BigDecimal.valueOf(position.getLeverage()))
                        .divide(position.getEntryPrice(), 8, RoundingMode.DOWN))
                .pnl(pnl)
                .pnlPercent(pnlPercent)
                .liquidationPrice(positionService.calculateLiquidationPrice(position))
                .status(position.getStatus())
                .openedAt(Date.from(position.getOpenedAt().atZone(ZoneId.systemDefault()).toInstant()))
                .build();
    }
}
