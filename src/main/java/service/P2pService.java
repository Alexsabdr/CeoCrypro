package service;

import dto.P2pOfferDto;
import model.P2pOffer;
import model.TradeSide;

import java.math.BigDecimal;
import java.util.List;

public interface P2pService {

    P2pOffer createOffer(Long makerId, Long coinId, TradeSide side, BigDecimal amount, BigDecimal price);

    P2pOffer acceptOffer(Long takerId, Long offerId);

    P2pOffer cancelOffer(Long makerId, Long offerId);

    List<P2pOfferDto> getOpenOffers(Long currentUserId, Long coinId, TradeSide side, int page, int size);

    long countOpenOffers(Long coinId, TradeSide side);

    List<P2pOffer> getUserOffers(Long userId, int page, int size);

    long countUserOffers(Long userId);
}