<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Кошельки"/>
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

<h1>Кошельки</h1>
<p class="lead">Всего на счетах:
    <strong class="mono"><fmt:formatNumber value="${totalValue}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false"/> USDT</strong></p>

<p class="links">
    <a class="btn" href="${ctx}/wallets/deposit">Пополнить</a>
    <a class="btn secondary" href="${ctx}/wallets/withdraw">Вывести на карту</a>
    <a class="btn secondary" href="${ctx}/wallets/send">Отправить крипту</a>
</p>

<div class="panel">
    <span class="label">Адрес вашего кошелька — по нему вам могут прислать монеты</span>
    <p><span class="hash" style="overflow-wrap:anywhere">${myAddress}</span>
        <button class="link" type="button" data-copy="${myAddress}">Скопировать</button></p>
</div>

<div class="table-wrap">
    <table>
        <thead><tr><th>Монета</th><th class="num">Количество</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="w" items="${wallets}">
            <tr>
                <td class="coin-cell"><c:set var="iconCoin" value="${w.coin}"/><%@ include file="/WEB-INF/jspf/coin-icon.jspf" %> <strong><c:out value="${w.coin.symbol}"/></strong> <span class="hint"><c:out value="${w.coin.name}"/></span></td>
                <td class="num mono"><fmt:formatNumber value="${w.amount}" minFractionDigits="0" maxFractionDigits="8" groupingUsed="false"/></td>
                <td>
                    <c:choose>
                        <c:when test="${w.coin.symbol == 'USDT'}"><a href="${ctx}/wallets/deposit">Пополнить</a>&nbsp;<a href="${ctx}/wallets/withdraw">Вывести</a></c:when>
                        <c:otherwise><a href="${ctx}/trade">Продать</a>&nbsp;<a href="${ctx}/wallets/send?coinId=${w.coin.id}">Отправить</a></c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty wallets}"><tr><td colspan="3" class="empty">Кошельков пока нет. Пополните баланс.</td></tr></c:if>
        </tbody>
    </table>
</div>

<h2>Переводы</h2>
<p class="hint">Входящие и исходящие переводы по вашему адресу. Входящий перевод зачисляется, когда попадёт в блок.</p>
<c:set var="transferList" value="${transfers}"/>
<%@ include file="/WEB-INF/jspf/transfers-table.jspf" %>

<script src="${ctx}/js/send.js?v=jq1" defer></script>

</main>
</body>
</html>
