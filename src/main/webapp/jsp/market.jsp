<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="Рынок"/>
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

<h1>Рынок</h1>
<p class="lead">Цены обновляются каждые несколько секунд.</p>

<c:set var="loggedIn" value="${not empty sessionScope.user}"/>
<c:if test="${loggedIn}">
    <label class="watch-filter"><input type="checkbox" id="only-favorites"> Только избранное</label>
</c:if>

<div class="table-wrap">
    <table>
        <thead>
        <tr><c:if test="${loggedIn}"><th></th></c:if><th>Монета</th><th>Описание</th><th class="num">Цена, USDT</th><th class="num">Волатильность (день)</th><th></th></tr>
        </thead>
        <tbody>
        <c:forEach var="coin" items="${coins}">
            <c:set var="favorite" value="${watchlist.contains(coin.id)}"/>
            <tr data-coin-row data-favorite="${favorite}">
                <c:if test="${loggedIn}">
                    <td class="watch-cell">
                        <c:if test="${coin.symbol != 'USDT'}">
                            <form class="watch-form" method="post" action="${ctx}/watchlist">
                                <input type="hidden" name="coinId" value="${coin.id}">
                                <button class="star ${favorite ? 'on' : ''}" type="submit" aria-pressed="${favorite}"
                                        title="${favorite ? 'Убрать из избранного' : 'Добавить в избранное'}">${favorite ? '★' : '☆'}</button>
                            </form>
                        </c:if>
                    </td>
                </c:if>
                <td class="coin-cell"><c:set var="iconCoin" value="${coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %> <strong><c:out value="${coin.symbol}"/></strong> <span class="hint"><c:out value="${coin.name}"/></span></td>
                <td><c:out value="${coin.description}"/></td>
                <td class="num mono"><span data-price-id="${coin.id}" data-value="${coin.price.toPlainString()}"><fmt:formatNumber value="${coin.price}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></span></td>
                <td class="num"><fmt:formatNumber value="${coin.volatility * 100}" maxFractionDigits="2"/>%</td>
                <td>
                    <c:if test="${coin.symbol != 'USDT'}">
                        <a class="btn small" href="${ctx}/trade?coinId=${coin.id}">Торговать</a>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty coins}"><tr><td colspan="${loggedIn ? 6 : 5}" class="empty">Активных монет нет.</td></tr></c:if>
        <tr id="no-favorites" hidden><td colspan="6" class="empty">В избранном пока пусто — нажмите ☆ рядом с монетой.</td></tr>
        </tbody>
    </table>
</div>

<script src="${ctx}/js/market.js?v=jq1" defer></script>
<script src="${ctx}/js/watchlist.js?v=jq1" defer></script>
</main>
</body>
</html>
