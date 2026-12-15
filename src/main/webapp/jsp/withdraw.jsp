<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Вывод средств"/>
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

<h1>Вывод средств</h1>
<p class="lead">Только на банковскую карту, вывод по СБП недоступен. Выводятся USDT; другие монеты сначала продайте в разделе <a href="${ctx}/trade">«Торговля»</a>. Стартовые ${startBonus} USDT, полученные при регистрации, вывести нельзя — ими можно только торговать.</p>

<c:choose>
    <c:when test="${withdrawable.signum() <= 0}">
        <div class="panel narrow">
            <p class="empty">Выводить нечего: на балансе <fmt:formatNumber value="${usdtBalance}" maxFractionDigits="8" groupingUsed="false"/> USDT,
                а стартовые ${startBonus} USDT остаются на бирже.</p>
            <a class="btn" href="${ctx}/wallets/deposit">Пополнить</a>
            <a class="btn secondary" href="${ctx}/wallets">Назад</a>
        </div>
    </c:when>
    <c:otherwise>
        <form class="panel narrow" id="withdraw-form" method="post" action="${ctx}/wallets/withdraw"
              data-balance="${withdrawable.toPlainString()}" data-ajax data-follow>
            <div class="field">
                <label for="amount">Сумма, USDT</label>
                <input id="amount" type="text" inputmode="decimal" name="amount" required>
                <span class="hint"><span id="balance-hint"></span> <button class="link" type="button" id="max-btn">Макс</button></span>
            </div>
            <div class="field">
                <label for="cardNumber">Номер карты получателя</label>
                <input id="cardNumber" name="cardNumber" type="text" inputmode="numeric" autocomplete="cc-number" placeholder="0000 0000 0000 0000" maxlength="19" required>
            </div>
            <p class="hint">Деньги никуда не уходят, номер карты только проверяется и нигде не сохраняется.</p>
            <button class="btn" type="submit">Вывести</button>
            <a class="btn secondary" href="${ctx}/wallets">Назад</a>
            <div class="message" data-message role="status"></div>
        </form>
        <script src="${ctx}/js/payment.js?v=jq1" defer></script>
        <script src="${ctx}/js/withdraw.js?v=jq1" defer></script>
    </c:otherwise>
</c:choose>

</main>
</body>
</html>
