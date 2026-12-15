<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Пользователи"/>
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

<h1>Пользователи</h1>

<div class="table-wrap">
    <table>
        <thead><tr><th>№</th><th>Логин</th><th>Имя</th><th>Email</th><th>Роль</th><th>Последний вход</th><th>Статус</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="u" items="${usersPage.items}">
            <tr>
                <td>${u.id}</td>
                <td><c:out value="${u.username}"/></td>
                <td><c:out value="${u.firstName}"/> <c:out value="${u.lastName}"/></td>
                <td><c:out value="${u.email}"/></td>
                <td>${u.role == 'ADMIN' ? 'Админ' : 'Пользователь'}</td>
                <td>${f:date(u.lastLoginAt)}</td>
                <td><c:if test="${u.blocked}"><span class="badge blocked">Заблокирован</span></c:if></td>
                <td>
                    <c:if test="${u.id != sessionScope.user.id}">
                        <form method="post" action="${ctx}/admin/users" data-ajax data-reload
                              data-confirm="${u.blocked ? 'Разблокировать пользователя?' : 'Заблокировать пользователя?'}">
                            <input type="hidden" name="userId" value="${u.id}">
                            <input type="hidden" name="action" value="${u.blocked ? 'unblock' : 'block'}">
                            <button class="btn small ${u.blocked ? 'secondary' : 'danger'}" type="submit">${u.blocked ? 'Разблокировать' : 'Заблокировать'}</button>
                        </form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty usersPage.items}"><tr><td colspan="8" class="empty">Пользователей нет.</td></tr></c:if>
        </tbody>
    </table>
</div>
<c:set var="pg" value="${usersPage}"/>
<c:set var="pgUrl" value="${ctx}/admin/users?"/>
<c:if test="${pg.totalPages > 1}">
    <nav class="pager" aria-label="Страницы">
        <c:if test="${pg.page > 1}"><a href="${pgUrl}page=${pg.page - 1}">Назад</a></c:if>
        <span>Страница ${pg.page} из ${pg.totalPages}</span>
        <c:if test="${pg.page < pg.totalPages}"><a href="${pgUrl}page=${pg.page + 1}">Вперёд</a></c:if>
    </nav>
</c:if>

</main>
</body>
</html>
