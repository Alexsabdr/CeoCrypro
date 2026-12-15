package service;

import model.Position;
import model.PositionSide;

import java.math.BigDecimal;
import java.util.List;

public interface PositionService {

    Position openPosition(Long userId, Long coinId, PositionSide side, BigDecimal margin, int leverage);

    Position closePosition(Long userId, Long positionId);

    BigDecimal calculatePnl(Position position, BigDecimal currentPrice);

    BigDecimal calculateLiquidationPrice(Position position);

    int liquidateExpiredPositions();

    List<Position> getOpenPositions(Long userId);

    List<Position> getClosedPositions(Long userId, int page, int size);

    long countClosedPositions(Long userId);
}