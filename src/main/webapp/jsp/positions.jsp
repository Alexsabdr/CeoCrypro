<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Позиции"/>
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

<h1>Позиции с плечом</h1>
<p class="lead">Маржа списывается с USDT. Если цена уходит против позиции, она ликвидируется, а маржа сгорает.</p>

<section class="panel chart-panel" id="price-chart">
    <div class="chart-head">
        <h2 id="chart-title">График</h2>
        <span class="chart-price mono" id="chart-price"></span>
        <span class="chart-change mono" id="chart-change"></span>
        <span class="hint chart-period" id="chart-period"></span>
        <div class="chart-modes" role="group">
            <button type="button" data-chart-mode="line">Линия</button>
            <button type="button" data-chart-mode="60">1м</button>
            <button type="button" data-chart-mode="300">5м</button>
        </div>
    </div>
    <div class="chart-box" id="chart-box"></div>
    <div class="chart-legend hint" id="chart-legend"></div>
</section>

<form class="panel" method="post" action="${ctx}/positions" data-ajax data-reload>
    <input type="hidden" name="action" value="open">
    <div class="row">
        <div class="field">
            <label for="coinId">Монета</label>
            <select id="coinId" name="coinId" required>
                <c:forEach var="coin" items="${coins}">
                    <c:if test="${coin.symbol != 'USDT'}">
                        <option value="${coin.id}" data-symbol="${coin.symbol}"><c:out value="${coin.symbol}"/> — <fmt:formatNumber value="${coin.price}" maxFractionDigits="8" groupingUsed="false"/></option>
                    </c:if>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <span class="label">Направление</span>
            <div class="choice">
                <label><input type="radio" name="side" value="LONG" checked> Рост (long)</label>
                <label><input type="radio" name="side" value="SHORT"> Падение (short)</label>
            </div>
        </div>
        <div class="field">
            <label for="margin">Маржа, USDT</label>
            <input id="margin" type="text" inputmode="decimal" name="margin" required>
        </div>
        <div class="field">
            <label for="leverage">Плечо (1–20)</label>
            <input id="leverage" type="number" name="leverage" min="1" max="20" value="2" required>
        </div>
        <button class="btn" type="submit">Открыть позицию</button>
    </div>
    <div class="message" data-message role="status"></div>
</form>

<h2>Открытые</h2>
<div class="table-wrap">
    <table>
        <thead>
        <tr><th>Монета</th><th>Тип</th><th class="num">Плечо</th><th class="num">Маржа</th><th class="num">Вход</th>
            <th class="num">Прибыль, USDT</th><th class="num">Прибыль, %</th><th class="num">Ликвидация</th><th></th></tr>
        </thead>
        <tbody>
        <c:forEach var="p" items="${openPositions}">
            <tr data-position-row data-id="${p.id}" data-symbol="${p.coinSymbol}" data-side="${p.side}"
                data-entry="${p.entryPrice}" data-liq="${p.liquidationPrice}"
                data-opened="${p.openedAt.time}" data-leverage="${p.leverage}">
                <td><strong><c:out value="${p.coinSymbol}"/></strong></td>
                <td>${p.side == 'LONG' ? 'Long' : 'Short'}</td>
                <td class="num">x${p.leverage}</td>
                <td class="num mono"><fmt:formatNumber value="${p.margin}" minFractionDigits="2" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${p.entryPrice}" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><span data-pnl class="${p.pnl.signum() > 0 ? 'pnl-positive' : (p.pnl.signum() < 0 ? 'pnl-negative' : '')}"><fmt:formatNumber value="${p.pnl}" minFractionDigits="4" maxFractionDigits="4" groupingUsed="false"/></span></td>
                <td class="num mono"><span data-pnl-percent class="${p.pnl.signum() > 0 ? 'pnl-positive' : (p.pnl.signum() < 0 ? 'pnl-negative' : '')}"><fmt:formatNumber value="${p.pnlPercent}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/>%</span></td>
                <td class="num mono"><span data-liq><fmt:formatNumber value="${p.liquidationPrice}" minFractionDigits="4" maxFractionDigits="4" groupingUsed="false"/></span></td>
                <td>
                    <form method="post" action="${ctx}/positions" data-ajax data-reload data-confirm="Закрыть позицию по текущей цене?">
                        <input type="hidden" name="action" value="close">
                        <input type="hidden" name="positionId" value="${p.id}">
                        <button class="btn small secondary" type="submit">Закрыть</button>
                    </form>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty openPositions}"><tr><td colspan="9" class="empty">Открытых позиций нет.</td></tr></c:if>
        </tbody>
    </table>
</div>

<h2>История</h2>
<div class="table-wrap">
    <table>
        <thead>
        <tr><th>Открыта</th><th>Закрыта</th><th>Монета</th><th>Тип</th><th class="num">Плечо</th><th class="num">Маржа</th>
            <th class="num">Вход</th><th class="num">Выход</th><th>Итог</th></tr>
        </thead>
        <tbody>
        <c:forEach var="p" items="${closedPage.items}">
            <tr>
                <td>${f:date(p.openedAt)}</td>
                <td>${f:date(p.closedAt)}</td>
                <td><c:out value="${p.coin.symbol}"/></td>
                <td>${p.side == 'LONG' ? 'Long' : 'Short'}</td>
                <td class="num">x${p.leverage}</td>
                <td class="num mono"><fmt:formatNumber value="${p.margin}" minFractionDigits="2" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${p.entryPrice}" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${p.closePrice}" maxFractionDigits="8" groupingUsed="false"/></td>
                <td>${p.status == 'LIQUIDATED' ? 'Ликвидирована' : 'Закрыта'}</td>
            </tr>
        </c:forEach>
        <c:if test="${empty closedPage.items}"><tr><td colspan="9" class="empty">Закрытых позиций пока нет.</td></tr></c:if>
        </tbody>
    </table>
</div>
<c:set var="pg" value="${closedPage}"/>
<c:set var="pgUrl" value="${ctx}/positions?"/>
<c:if test="${pg.totalPages > 1}">
    <nav class="pager" aria-label="Страницы">
        <c:if test="${pg.page > 1}"><a href="${pgUrl}page=${pg.page - 1}">Назад</a></c:if>
        <span>Страница ${pg.page} из ${pg.totalPages}</span>
        <c:if test="${pg.page < pg.totalPages}"><a href="${pgUrl}page=${pg.page + 1}">Вперёд</a></c:if>
    </nav>
</c:if>

<script src="${ctx}/js/positions.js?v=jq1" defer></script>
<script src="${ctx}/js/price-chart.js?v=jq1" defer></script>
</main>
</body>
</html>
