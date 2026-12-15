<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Поддержка"/>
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

<h1>Поддержка</h1>
<p class="lead">Опишите проблему, и администратор ответит в обращении.</p>

<form class="panel" method="post" action="${ctx}/support" data-ajax data-follow>
    <h2>Новое обращение</h2>
    <div class="field wide" style="margin-bottom:12px">
        <label for="subject">Тема</label>
        <input id="subject" type="text" name="subject" maxlength="128" required>
    </div>
    <div class="field wide" style="margin-bottom:12px">
        <label for="text">Сообщение</label>
        <textarea id="text" name="text" required></textarea>
    </div>
    <button class="btn" type="submit">Отправить обращение</button>
    <div class="message" data-message role="status"></div>
</form>

<h2>Мои обращения</h2>
<div class="table-wrap">
    <table>
        <thead><tr><th>№</th><th>Тема</th><th>Статус</th><th>Создано</th></tr></thead>
        <tbody>
        <c:forEach var="t" items="${tickets}">
            <tr>
                <td>${t.id}</td>
                <td><a href="${ctx}/support/ticket?id=${t.id}"><c:out value="${t.subject}"/></a></td>
                <td><span class="badge ${t.status == 'OPEN' ? 'open' : (t.status == 'ANSWERED' ? 'answered' : '')}">${t.status == 'OPEN' ? 'Открыто' : (t.status == 'ANSWERED' ? 'Есть ответ' : 'Закрыто')}</span></td>
                <td><c:out value="${t.createdAt}"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty tickets}"><tr><td colspan="4" class="empty">Обращений пока нет.</td></tr></c:if>
        </tbody>
    </table>
</div>

</main>
</body>
</html>
