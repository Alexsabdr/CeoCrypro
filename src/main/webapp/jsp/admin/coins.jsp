<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="Монеты"/>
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

<h1>Монеты</h1>

<form class="panel" method="post" action="${ctx}/admin/coins" enctype="multipart/form-data" data-ajax data-follow>
    <h2>${empty editCoin ? 'Новая монета' : 'Редактирование монеты'}</h2>
    <input type="hidden" name="action" value="${empty editCoin ? 'create' : 'update'}">
    <c:if test="${not empty editCoin}"><input type="hidden" name="id" value="${editCoin.id}"></c:if>
    <div class="row">
        <div class="field">
            <label for="symbol">Символ (2–10 знаков)</label>
            <input id="symbol" type="text" name="symbol" maxlength="10" value="<c:out value='${editCoin.symbol}'/>" required>
        </div>
        <div class="field">
            <label for="name">Название</label>
            <input id="name" type="text" name="name" maxlength="64" value="<c:out value='${editCoin.name}'/>" required>
        </div>
        <div class="field">
            <label for="price">Цена, USDT</label>
            <input id="price" type="text" inputmode="decimal" name="price" value="${empty editCoin ? '' : editCoin.price.toPlainString()}" required>
        </div>
        <div class="field">
            <label for="volatility">Дневная волатильность (0–0.5, например 0.05 = 5% в день)</label>
            <input id="volatility" type="text" inputmode="decimal" name="volatility" value="${empty editCoin ? '0.05' : editCoin.volatility.toPlainString()}" required>
        </div>
    </div>
    <div class="field wide" style="margin:12px 0">
        <label for="description">Описание</label>
        <textarea id="description" name="description"><c:out value="${editCoin.description}"/></textarea>
    </div>
    <div class="field" style="margin:0 0 12px">
        <label for="icon">Иконка: JPG, PNG, WEBP или GIF, до 5 МБ</label>
        <c:if test="${not empty editCoin.iconFileId}"><span><c:set var="iconCoin" value="${editCoin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %> <span class="hint">текущая, выберите файл, чтобы заменить</span></span></c:if>
        <input id="icon" type="file" name="icon" accept="image/jpeg,image/png,image/webp,image/gif">
    </div>
    <div class="choice"><label><input type="checkbox" name="active" ${empty editCoin or editCoin.active ? 'checked' : ''}> Торги включены</label></div>
    <button class="btn" type="submit">${empty editCoin ? 'Добавить монету' : 'Сохранить изменения'}</button>
    <c:if test="${not empty editCoin}"><a class="btn secondary" href="${ctx}/admin/coins">Отмена</a></c:if>
    <div class="message" data-message role="status"></div>
</form>

<div class="table-wrap">
    <table>
        <thead><tr><th>Монета</th><th class="num">Цена</th><th class="num">Волатильность (день)</th><th>Статус</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="coin" items="${coins}">
            <tr>
                <td class="coin-cell"><c:set var="iconCoin" value="${coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %> <strong><c:out value="${coin.symbol}"/></strong> <span class="hint"><c:out value="${coin.name}"/></span></td>
                <td class="num mono"><fmt:formatNumber value="${coin.price}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num"><fmt:formatNumber value="${coin.volatility}" maxFractionDigits="4"/></td>
                <td>${coin.active ? 'Активна' : 'Выключена'}</td>
                <td>
                    <a href="${ctx}/admin/coins?edit=${coin.id}">Изменить</a>
                    <form method="post" action="${ctx}/admin/coins" data-ajax data-reload data-confirm="Удалить монету? Если по ней были операции, её можно только выключить.">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="id" value="${coin.id}">
                        &nbsp;<button class="link" type="submit" style="color:var(--loss)">Удалить</button>
                    </form>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty coins}"><tr><td colspan="5" class="empty">Монет нет. Добавьте первую выше.</td></tr></c:if>
        </tbody>
    </table>
</div>

</main>
</body>
</html>
