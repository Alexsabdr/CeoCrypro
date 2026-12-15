<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Торговля"/>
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

<h1>Торговля</h1>
<p class="lead">Покупка и продажа монет за USDT по текущей цене.</p>

<form class="panel" id="trade-form" method="post" action="${ctx}/trade" data-ajax data-reload
      data-usdt-balance="${usdtBalance.toPlainString()}">
    <div class="row">
        <div class="field">
            <label for="coinId">Монета</label>
            <select id="coinId" name="coinId" required>
                <c:forEach var="coin" items="${coins}">
                    <c:if test="${coin.symbol != 'USDT'}">
                        <option value="${coin.id}" data-symbol="${coin.symbol}" data-price="${coin.price.toPlainString()}"
                                data-balance="${empty balances[coin.id] ? '0' : balances[coin.id].toPlainString()}"
                                ${coin.id == selectedCoinId ? 'selected' : ''}>
                            <c:out value="${coin.symbol}"/> — <fmt:formatNumber value="${coin.price}" maxFractionDigits="8" groupingUsed="false"/> USDT
                        </option>
                    </c:if>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <span class="label">Действие</span>
            <div class="choice">
                <label><input type="radio" name="side" value="BUY" checked> Купить</label>
                <label><input type="radio" name="side" value="SELL"> Продать</label>
            </div>
        </div>
        <div class="field wide">
            <label for="amount">Количество монет</label>
            <input id="amount" type="text" inputmode="decimal" name="amount" placeholder="0.5" required>
            <span class="hint"><span id="trade-hint"></span> <button class="link" type="button" id="trade-max">Макс</button></span>
            <input type="hidden" name="max" value="">
        </div>
        <button class="btn" type="submit">Выполнить сделку</button>
    </div>
    <div class="message" data-message role="status"></div>
</form>

<h2>Балансы</h2>
<div class="table-wrap">
    <table>
        <thead><tr><th>Монета</th><th class="num">Количество</th></tr></thead>
        <tbody>
        <c:forEach var="w" items="${wallets}">
            <tr>
                <td class="coin-cell"><c:set var="iconCoin" value="${w.coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %> <strong><c:out value="${w.coin.symbol}"/></strong></td>
                <td class="num mono"><fmt:formatNumber value="${w.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty wallets}"><tr><td colspan="2" class="empty">Кошельки пока пустые.</td></tr></c:if>
        </tbody>
    </table>
</div>

<h2>Мои сделки</h2>
<div class="table-wrap">
    <table>
        <thead>
        <tr><th>Время</th><th>Монета</th><th>Тип</th><th class="num">Количество</th><th class="num">Цена</th><th class="num">Сумма, USDT</th></tr>
        </thead>
        <tbody>
        <c:forEach var="t" items="${tradesPage.items}">
            <tr>
                <td>${f:millis(t.createdAt)}</td>
                <td><c:out value="${t.coin.symbol}"/></td>
                <td>${t.side == 'BUY' ? 'Покупка' : 'Продажа'}</td>
                <td class="num mono"><fmt:formatNumber value="${t.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${t.price}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${t.amount * t.price}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty tradesPage.items}"><tr><td colspan="6" class="empty">Сделок пока нет. Совершите первую выше.</td></tr></c:if>
        </tbody>
    </table>
</div>
<c:set var="pg" value="${tradesPage}"/>
<c:set var="pgUrl" value="${ctx}/trade?"/>
<c:if test="${pg.totalPages > 1}">
    <nav class="pager" aria-label="Страницы">
        <c:if test="${pg.page > 1}"><a href="${pgUrl}page=${pg.page - 1}">Назад</a></c:if>
        <span>Страница ${pg.page} из ${pg.totalPages}</span>
        <c:if test="${pg.page < pg.totalPages}"><a href="${pgUrl}page=${pg.page + 1}">Вперёд</a></c:if>
    </nav>
</c:if>

<script src="${ctx}/js/trade.js?v=jq1" defer></script>
</main>
</body>
</html>
