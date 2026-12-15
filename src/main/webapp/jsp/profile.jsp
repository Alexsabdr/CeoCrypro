<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Профиль"/>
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

<section class="panel profile-card">
    <label class="avatar-picker" for="avatar" title="Сменить фото">
        <c:choose>
            <c:when test="${not empty profile.avatarFileId}">
                <img id="avatar-preview" class="avatar avatar-xl" src="${ctx}/files?id=${profile.avatarFileId}" alt="Аватар">
            </c:when>
            <c:otherwise>
                <span id="avatar-preview" class="avatar avatar-xl"><c:out value="${profile.firstName.substring(0, 1).toUpperCase()}${profile.lastName.substring(0, 1).toUpperCase()}"/></span>
            </c:otherwise>
        </c:choose>
        <span class="avatar-edit">Сменить</span>
    </label>
    <div>
        <h1><c:out value="${profile.firstName}"/> <c:out value="${profile.lastName}"/></h1>
        <p class="profile-meta">@<c:out value="${profile.username}"/> · <c:out value="${profile.email}"/></p>
        <p class="profile-meta">С нами с ${f:date(profile.createdAt)}</p>
    </div>
</section>

<form class="panel narrow" method="post" action="${ctx}/profile" enctype="multipart/form-data" data-ajax data-reload>
    <h2>Данные</h2>
    <div class="field">
        <label for="firstName">Имя</label>
        <input id="firstName" type="text" name="firstName" value="<c:out value='${profile.firstName}'/>" required>
    </div>
    <div class="field">
        <label for="lastName">Фамилия</label>
        <input id="lastName" type="text" name="lastName" value="<c:out value='${profile.lastName}'/>" required>
    </div>
    <div class="field">
        <label for="avatar">Фото профиля</label>
        <input id="avatar" type="file" name="avatar" accept="image/jpeg,image/png,image/webp,image/gif">
        <span class="hint">JPG, PNG, WEBP или GIF, до 5 МБ. Фото сохраняется сразу после выбора.</span>
    </div>
    <button class="btn" type="submit">Сохранить</button>
    <div class="message" data-message role="status"></div>
</form>

<h2>Портфель</h2>
<p class="lead">
    Всего: <strong class="mono"><fmt:formatNumber value="${portfolio.totalUsdt}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/> USDT</strong>.
    Результат: <strong class="mono ${portfolio.profitUsdt.signum() > 0 ? 'pnl-positive' : (portfolio.profitUsdt.signum() < 0 ? 'pnl-negative' : '')}"><fmt:formatNumber value="${portfolio.profitUsdt}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/> USDT
    (<fmt:formatNumber value="${portfolio.profitPercent}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/>%)</strong>
</p>
<div class="table-wrap">
    <table>
        <thead><tr><th>Монета</th><th class="num">Количество</th><th class="num">Стоимость, USDT</th><th class="num">Доля</th></tr></thead>
        <tbody>
        <c:forEach var="h" items="${portfolio.holdings}">
            <tr>
                <td><strong><c:out value="${h.coin.symbol}"/></strong></td>
                <td class="num mono"><fmt:formatNumber value="${h.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td class="num mono"><fmt:formatNumber value="${h.valueUsdt}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/></td>
                <td class="num"><fmt:formatNumber value="${h.sharePercent}" minFractionDigits="1" maxFractionDigits="1" groupingUsed="false"/>%</td>
            </tr>
        </c:forEach>
        <c:if test="${empty portfolio.holdings}"><tr><td colspan="4" class="empty">В портфеле пока ничего нет.</td></tr></c:if>
        </tbody>
    </table>
</div>

<script src="${ctx}/js/profile.js?v=jq1" defer></script>
</main>
</body>
</html>
