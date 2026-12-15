<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="P2P"/>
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

<h1>P2P-объявления</h1>
<p class="lead">Торгуйте напрямую с другими участниками по своей цене. Монеты или USDT на сумму объявления блокируются до сделки или отмены.</p>

<form class="panel" id="offer-form" method="post" action="${ctx}/p2p" data-ajax data-reload data-max-deviation="${maxPriceDeviation}" data-usdt-balance="${usdtBalance}">
    <h2>Новое объявление</h2>
    <input type="hidden" name="action" value="create">
    <div class="row">
        <div class="field">
            <label for="newCoin">Монета</label>
            <select id="newCoin" name="coinId" required>
                <c:forEach var="coin" items="${coins}">
                    <c:if test="${coin.symbol != 'USDT'}"><option value="${coin.id}" data-price="${coin.price}" data-balance="${empty balances[coin.id] ? 0 : balances[coin.id]}"><c:out value="${coin.symbol}"/></option></c:if>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <span class="label">Я хочу</span>
            <div class="choice">
                <label><input type="radio" name="side" value="SELL" checked> Продать</label>
                <label><input type="radio" name="side" value="BUY"> Купить</label>
            </div>
        </div>
        <div class="field wide">
            <label for="newAmount">Количество</label>
            <input id="newAmount" type="text" inputmode="decimal" name="amount" required>
            <span class="hint"><span id="balance-hint"></span> <button class="link" type="button" id="max-btn">Макс</button></span>
        </div>
        <div class="field wide">
            <label for="newPrice">Цена за монету, USDT</label>
            <input id="newPrice" type="text" inputmode="decimal" name="price" required>
            <span class="hint" id="price-hint"></span>
        </div>
        <button class="btn" type="submit">Создать</button>
    </div>
    <div class="message" data-message role="status"></div>
</form>

<form class="panel" method="get" action="${ctx}/p2p">
    <div class="row">
        <div class="field">
            <label for="fCoin">Монета</label>
            <select id="fCoin" name="coinId">
                <option value="">Все</option>
                <c:forEach var="coin" items="${coins}">
                    <c:if test="${coin.symbol != 'USDT'}"><option value="${coin.id}" ${coin.id == coinId ? 'selected' : ''}><c:out value="${coin.symbol}"/></option></c:if>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <label for="fSide">Тип</label>
            <select id="fSide" name="side">
                <option value="">Все</option>
                <option value="SELL" ${side == 'SELL' ? 'selected' : ''}>Продают</option>
                <option value="BUY" ${side == 'BUY' ? 'selected' : ''}>Покупают</option>
            </select>
        </div>
        <button class="btn secondary" type="submit">Показать</button>
    </div>
</form>

<h2>Открытые объявления</h2>
<div class="table-wrap">
    <table>
        <thead>
        <tr><th>Автор</th><th>Монета</th><th>Хочет</th><th class="num">Количество</th><th class="num">Цена</th><th class="num">Сумма, USDT</th><th></th></tr>
        </thead>
        <tbody>
        <c:forEach var="o" items="${offersPage.items}">
            <tr>
                <td><c:out value="${o.makerUsername}"/></td>
                <td><strong><c:out value="${o.coinSymbol}"/></strong></td>
                <td>${o.side == 'SELL' ? 'Продать' : 'Купить'}</td>
                <td class="num mono"><fmt:formatNumber value="${o.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${o.price}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${o.totalUsdt}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/></td>
                <td>
                    <form method="post" action="${ctx}/p2p" data-ajax data-reload
                          data-confirm="${o.mine ? 'Отменить объявление?' : 'Принять объявление?'}">
                        <input type="hidden" name="action" value="${o.mine ? 'cancel' : 'accept'}">
                        <input type="hidden" name="offerId" value="${o.id}">
                        <button class="btn small ${o.mine ? 'secondary' : ''}" type="submit">${o.mine ? 'Отменить' : 'Принять'}</button>
                    </form>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty offersPage.items}"><tr><td colspan="7" class="empty">Открытых объявлений нет. Создайте своё выше.</td></tr></c:if>
        </tbody>
    </table>
</div>
<c:set var="pg" value="${offersPage}"/>
<c:set var="pgUrl" value="${ctx}/p2p?coinId=${coinId}&side=${side}&"/>
<c:if test="${pg.totalPages > 1}">
    <nav class="pager" aria-label="Страницы">
        <c:if test="${pg.page > 1}"><a href="${pgUrl}page=${pg.page - 1}">Назад</a></c:if>
        <span>Страница ${pg.page} из ${pg.totalPages}</span>
        <c:if test="${pg.page < pg.totalPages}"><a href="${pgUrl}page=${pg.page + 1}">Вперёд</a></c:if>
    </nav>
</c:if>

<h2>Мои объявления и сделки</h2>
<div class="table-wrap">
    <table>
        <thead><tr><th>Создано</th><th>Монета</th><th>Тип</th><th class="num">Количество</th><th class="num">Цена</th><th>Статус</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="o" items="${myOffers}">
            <tr>
                <td>${f:date(o.createdAt)}</td>
                <td><c:out value="${o.coin.symbol}"/></td>
                <c:choose>
                    <c:when test="${o.makerId == sessionScope.user.id}">
                        <td>${o.side == 'SELL' ? (o.status == 'COMPLETED' ? 'Продал' : 'Продаю') : (o.status == 'COMPLETED' ? 'Купил' : 'Покупаю')}</td>
                    </c:when>
                    <c:otherwise>
                        <td>${o.side == 'SELL' ? 'Купил у ' : 'Продал '}<c:out value="${o.makerUsername}"/></td>
                    </c:otherwise>
                </c:choose>
                <td class="num mono"><fmt:formatNumber value="${o.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${o.price}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td>${o.status == 'OPEN' ? 'Открыто' : (o.status == 'COMPLETED' ? 'Исполнено' : 'Отменено')}</td>
                <td>
                    <c:if test="${o.status == 'OPEN' and o.makerId == sessionScope.user.id}">
                        <form method="post" action="${ctx}/p2p" data-ajax data-reload data-confirm="Отменить объявление?">
                            <input type="hidden" name="action" value="cancel">
                            <input type="hidden" name="offerId" value="${o.id}">
                            <button class="btn small secondary" type="submit">Отменить</button>
                        </form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty myOffers}"><tr><td colspan="7" class="empty">Своих объявлений пока нет.</td></tr></c:if>
        </tbody>
    </table>
</div>

<script src="${ctx}/js/p2p.js?v=3" defer></script>
</main>
</body>
</html>
