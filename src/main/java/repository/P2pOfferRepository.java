package repository;

import model.P2pOffer;
import model.TradeSide;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface P2pOfferRepository {

    P2pOffer save(Connection connection, P2pOffer offer);

    Optional<P2pOffer> findByIdForUpdate(Connection connection, Long id);

    void update(Connection connection, P2pOffer offer);

    List<P2pOffer> findOpenOffers(Long coinId, TradeSide side, int limit, int offset);

    long countOpenOffers(Long coinId, TradeSide side);

    List<P2pOffer> findByUser(Long userId, int limit, int offset);

    long countByUser(Long userId);
}