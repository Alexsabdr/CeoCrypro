<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Обращение"/>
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

<h1><c:out value="${ticket.subject}"/></h1>
<p class="lead">
    Обращение №${ticket.id}
    <c:if test="${sessionScope.user.admin}"> от <c:out value="${ticket.username}"/></c:if>,
    <span class="badge ${ticket.status == 'OPEN' ? 'open' : (ticket.status == 'ANSWERED' ? 'answered' : '')}">${ticket.status == 'OPEN' ? 'Открыто' : (ticket.status == 'ANSWERED' ? 'Есть ответ' : 'Закрыто')}</span>
</p>

<div class="panel" id="chat" data-ticket-id="${ticket.id}"
     data-last-id="${empty messages ? 0 : messages[messages.size() - 1].id}"
     data-file-url="${ctx}/files?ticket=${ticket.id}&id=">
    <div id="chat-messages" aria-live="polite">
        <c:forEach var="m" items="${messages}">
            <div class="chat-message ${m.mine ? 'mine' : ''} ${m.fromAdmin ? 'admin' : ''}" data-id="${m.id}">
                <div class="chat-head"><c:out value="${m.senderUsername}"/>${m.fromAdmin ? ' (поддержка)' : ''} · <c:out value="${m.createdAt}"/></div>
                <div class="chat-text"><c:out value="${m.text}"/></div>
                <c:if test="${not empty m.fileId}">
                    <a class="chat-file" href="${ctx}/files?ticket=${ticket.id}&id=${m.fileId}"><c:out value="${empty m.fileName ? 'Вложение' : m.fileName}"/></a>
                </c:if>
            </div>
        </c:forEach>
    </div>

    <c:choose>
        <c:when test="${ticket.status != 'CLOSED'}">
            <form id="chat-form" method="post" action="${ctx}/support/ticket" enctype="multipart/form-data">
                <input type="hidden" name="id" value="${ticket.id}">
                <input type="hidden" name="action" value="send">
                <div class="field wide" style="margin-bottom:10px">
                    <label for="chat-text">Сообщение</label>
                    <textarea id="chat-text" name="text" required></textarea>
                </div>
                <div class="row">
                    <div class="field"><label for="chat-file">Файл (необязательно)</label><input id="chat-file" type="file" name="file"></div>
                    <button class="btn" type="submit">Отправить</button>
                </div>
                <div class="message" data-message role="alert"></div>
            </form>
        </c:when>
        <c:otherwise><p class="hint">Обращение закрыто. Если вопрос остался, создайте новое.</p></c:otherwise>
    </c:choose>
</div>

<c:if test="${ticket.status != 'CLOSED'}">
    <form method="post" action="${ctx}/support/ticket" data-ajax data-reload data-confirm="Закрыть обращение?">
        <input type="hidden" name="id" value="${ticket.id}">
        <input type="hidden" name="action" value="close">
        <button class="btn secondary" type="submit">Закрыть обращение</button>
        <span class="message" data-message></span>
    </form>
</c:if>

<p><a href="${ctx}${sessionScope.user.admin ? '/admin/tickets' : '/support'}">К списку обращений</a></p>

<script src="${ctx}/js/support-chat.js?v=jq1" defer></script>
</main>
</body>
</html>
