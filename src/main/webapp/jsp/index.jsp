<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="Главная"/>
<fmt:setLocale value="en_US"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="ctx" content="${ctx}">
    <title><c:out value="${pageTitle}"/> — CeoCrypto</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=IBM+Plex+Mono:wght@400;500&family=IBM+Plex+Sans:wght@400;600;700&display=swap">
    <link rel="stylesheet" href="${ctx}/css/style.css?v=6">
    <script src="https://code.jquery.com/jquery-3.7.1.min.js" integrity="sha256-/JqT3SQfawRcv/BIHPThkBvs0OEvtFFmqPF/lYI/Cxo=" crossorigin="anonymous"></script>
    <script src="${ctx}/js/app.js?v=jq1" defer></script>
</head>
<body>
<header class="top">
    <a class="brand" href="${ctx}/">CeoCrypto</a>
    <nav>
        <a href="${ctx}/market">Рынок</a>
        <c:if test="${not empty sessionScope.user}">
            <a href="${ctx}/trade">Торговля</a>
            <a href="${ctx}/wallets">Кошельки</a>
            <a href="${ctx}/positions">Позиции</a>
            <a href="${ctx}/p2p">P2P</a>
        </c:if>
        <a href="${ctx}/blocks">Переводы</a>
        <c:if test="${not empty sessionScope.user}">
            <a href="${ctx}/support">Поддержка</a>
            <c:if test="${sessionScope.user.admin}"><a href="${ctx}/admin">Админка</a></c:if>
        </c:if>
    </nav>
    <div class="who">
        <c:choose>
            <c:when test="${not empty sessionScope.user}">
                <c:if test="${not empty navUsdtAvailable}">
                    <span class="balance"><fmt:formatNumber value="${navUsdtAvailable}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/> USDT</span>
                </c:if>
                <a class="who-user" href="${ctx}/profile"><c:choose><c:when test="${not empty sessionScope.user.avatarFileId}"><img class="avatar avatar-sm" src="${ctx}/files?id=${sessionScope.user.avatarFileId}" alt=""></c:when><c:otherwise><span class="avatar avatar-sm"><c:out value="${sessionScope.user.username.substring(0, 1).toUpperCase()}"/></span></c:otherwise></c:choose><c:out value="${sessionScope.user.username}"/></a>
                <form method="post" action="${ctx}/logout"><button class="link" type="submit">Выйти</button></form>
            </c:when>
            <c:otherwise>
                <a href="${ctx}/login">Войти</a>
                <a href="${ctx}/register">Регистрация</a>
            </c:otherwise>
        </c:choose>
    </div>
</header>
<main>
<c:if test="${not empty message}"><p class="notice ok" role="status"><c:out value="${message}"/></p></c:if>
<c:if test="${not empty error}"><p class="notice error" role="alert"><c:out value="${error}"/></p></c:if>

<section class="hero">
    <div>
        <h1>Торгуй криптой. <em>Учись</em> без риска.</h1>
        <p class="hero-sub">Спот · Фьючерсы · P2P · Блокчейн переводов</p>

        <c:choose>
            <c:when test="${empty sessionScope.user}">
                <form class="hero-signup" method="get" action="${ctx}/register">
                    <input type="email" name="email" placeholder="Email" aria-label="Email" autocomplete="email">
                    <button class="btn" type="submit">Получить 100 USDT</button>
                </form>
                <p class="hero-note">Уже есть аккаунт? <a href="${ctx}/login">Войти</a></p>
            </c:when>
            <c:otherwise>
                <div class="hero-actions">
                    <a class="btn" href="${ctx}/trade">Перейти к торговле</a>
                    <a class="btn secondary" href="${ctx}/positions">Фьючерсы</a>
                </div>
                <p class="hero-note">С возвращением, <c:out value="${sessionScope.user.username}"/>!</p>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="hero-cards">
        <c:if test="${not empty trending}">
            <div class="card">
                <p class="card-title">🔥 В тренде</p>
                <div class="trend-coin">
                    <c:set var="iconCoin" value="${trending}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %>
                    <c:out value="${trending.symbol}"/> <span class="hint"><c:out value="${trending.name}"/></span>
                </div>
                <div class="trend-row">
                    <c:set var="td" value="${trending.price >= 1 ? 2 : 6}"/>
                    <span class="trend-price" data-price-id="${trending.id}" data-digits="${td}" data-value="${trending.price.toPlainString()}"><fmt:formatNumber value="${trending.price}" minFractionDigits="${td}" maxFractionDigits="${td}" groupingUsed="false"/></span>
                    <c:set var="tc" value="${changes[trending.id]}"/>
                    <span class="mono ${tc.signum() >= 0 ? 'pnl-positive' : 'pnl-negative'}">${tc.signum() >= 0 ? '+' : ''}${tc}%</span>
                </div>
                <svg class="spark" id="spark" data-coin-id="${trending.id}" viewBox="0 0 300 70" preserveAspectRatio="none" aria-hidden="true"></svg>
            </div>
        </c:if>

        <div class="card">
            <div class="tabs" role="tablist">
                <button class="tab active" type="button" data-tab="spot">Популярные монеты</button>
                <button class="tab" type="button" data-tab="futures">Фьючерсы</button>
                <c:if test="${favorites != null}"><button class="tab" type="button" data-tab="favorites">Избранное</button></c:if>
            </div>
            <c:forEach var="mode" items="spot,futures">
                <ul class="coin-list" data-panel="${mode}" ${mode == 'futures' ? 'hidden' : ''}>
                    <c:forEach var="coin" items="${coins}" end="4">
                        <c:set var="ch" value="${changes[coin.id]}"/>
                        <li>
                            <a href="${mode == 'spot' ? ctx.concat('/trade') : ctx.concat('/positions')}">
                                <c:set var="iconCoin" value="${coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %>
                                <span><c:out value="${coin.symbol}"/> <span class="hint"><c:out value="${coin.name}"/><c:if test="${mode == 'futures'}"> · фьючерс</c:if></span></span>
                                <c:set var="cd" value="${coin.price >= 1 ? 2 : 6}"/>
                                <span class="price" data-price-id="${coin.id}" data-digits="${cd}" data-value="${coin.price.toPlainString()}"><fmt:formatNumber value="${coin.price}" minFractionDigits="${cd}" maxFractionDigits="${cd}" groupingUsed="false"/></span>
                                <span class="change ${ch.signum() >= 0 ? 'pnl-positive' : 'pnl-negative'}">${ch.signum() >= 0 ? '+' : ''}${ch}%</span>
                            </a>
                        </li>
                    </c:forEach>
                    <c:if test="${empty coins}"><li class="empty">Монет пока нет.</li></c:if>
                </ul>
            </c:forEach>
            <c:if test="${favorites != null}">
                <ul class="coin-list" data-panel="favorites" hidden>
                    <c:forEach var="coin" items="${favorites}">
                        <c:set var="ch" value="${changes[coin.id]}"/>
                        <li>
                            <a href="${ctx}/trade?coinId=${coin.id}">
                                <c:set var="iconCoin" value="${coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %>
                                <span>★ <c:out value="${coin.symbol}"/> <span class="hint"><c:out value="${coin.name}"/></span></span>
                                <c:set var="cd" value="${coin.price >= 1 ? 2 : 6}"/>
                                <span class="price" data-price-id="${coin.id}" data-digits="${cd}" data-value="${coin.price.toPlainString()}"><fmt:formatNumber value="${coin.price}" minFractionDigits="${cd}" maxFractionDigits="${cd}" groupingUsed="false"/></span>
                                <span class="change ${ch.signum() >= 0 ? 'pnl-positive' : 'pnl-negative'}">${ch.signum() >= 0 ? '+' : ''}${ch}%</span>
                            </a>
                        </li>
                    </c:forEach>
                    <c:if test="${empty favorites}"><li class="empty">Пока пусто. Отметьте монеты звёздочкой ☆ на странице <a href="${ctx}/market">«Рынок»</a>.</li></c:if>
                </ul>
            </c:if>
        </div>
    </div>
</section>

<section class="hero-stats">
    <div><strong>${stats.usersCount}</strong><span>Пользователей</span></div>
    <div><strong>${stats.tradesCount}</strong><span>Сделок</span></div>
    <div><strong>${fn:length(coins)}</strong><span>Монет в торговле</span></div>
    <div><strong>${stats.blocksCount}</strong><span>Блоков в цепочке</span></div>
</section>

<h2>Что можно делать</h2>
<div class="features">
    <a class="feature" href="${ctx}/trade"><span class="feature-icon">⇄</span><b>Спотовая торговля</b><span>Покупай и продавай монеты по рыночной цене.</span></a>
    <a class="feature" href="${ctx}/positions"><span class="feature-icon">📈</span><b>Фьючерсы с плечом</b><span>Long и short до x20, график цены и ликвидация.</span></a>
    <a class="feature" href="${ctx}/p2p"><span class="feature-icon">🤝</span><b>P2P-объявления</b><span>Торгуй напрямую с другими участниками по своей цене.</span></a>
    <a class="feature" href="${ctx}/blocks"><span class="feature-icon">⛓</span><b>Блокчейн переводов</b><span>Переводы крипты по адресу попадают в блоки, цепочку можно проверить.</span></a>
</div>

<script src="${ctx}/js/market.js?v=jq1" defer></script>
<script src="${ctx}/js/home.js?v=jq1" defer></script>
</main>
</body>
</html>
