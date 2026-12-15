<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Перевод крипты"/>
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

<h1>Перевод крипты</h1>
<p class="lead">Отправьте монеты на адрес другого пользователя CeoCrypto или на внешний кошелёк. Перевод попадёт в блокчейн:
    у вас монеты спишутся сразу, а получатель увидит их, когда перевод войдёт в блок (сервер майнит блок раз в минуту).</p>

<div class="panel narrow">
    <span class="label">Ваш адрес для получения</span>
    <p><span class="hash" id="my-address" style="overflow-wrap:anywhere">${myAddress}</span>
        <button class="link" type="button" data-copy="${myAddress}">Скопировать</button></p>
</div>

<c:choose>
    <c:when test="${empty wallets}">
        <div class="panel narrow">
            <p class="empty">Отправлять нечего: все кошельки пустые.</p>
            <a class="btn" href="${ctx}/wallets/deposit">Пополнить</a>
            <a class="btn secondary" href="${ctx}/wallets">Назад</a>
        </div>
    </c:when>
    <c:otherwise>
        <form class="panel narrow" id="send-form" method="post" action="${ctx}/wallets/send" data-ajax data-follow
              data-start-bonus="${startBonus}">
            <div class="field">
                <label for="coinId">Монета</label>
                <select id="coinId" name="coinId" required>
                    <c:forEach var="w" items="${wallets}">
                        <option value="${w.coin.id}" data-symbol="${w.coin.symbol}" data-balance="${w.amount.toPlainString()}"
                                ${w.coin.id == selectedCoinId ? 'selected' : ''}><c:out value="${w.coin.symbol}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="field">
                <label for="address">Адрес получателя</label>
                <input id="address" name="address" type="text" autocomplete="off" spellcheck="false" placeholder="ceo…" required>
                <span class="hint">Адрес CeoCrypto начинается с ceo. Любой другой адрес считается внешним — монеты уйдут с биржи.</span>
            </div>
            <div class="field">
                <label for="amount">Количество</label>
                <input id="amount" type="text" inputmode="decimal" name="amount" required>
                <span class="hint"><span id="send-hint"></span> <button class="link" type="button" id="send-max">Макс</button></span>
            </div>
            <p class="hint">Стартовые ${startBonus} USDT отправить нельзя, как и вывести, — ими можно только торговать.</p>
            <button class="btn" type="submit">Отправить</button>
            <a class="btn secondary" href="${ctx}/wallets">Назад</a>
            <div class="message" data-message role="status"></div>
        </form>
        <script src="${ctx}/js/send.js?v=jq1" defer></script>
    </c:otherwise>
</c:choose>

</main>
</body>
</html>
