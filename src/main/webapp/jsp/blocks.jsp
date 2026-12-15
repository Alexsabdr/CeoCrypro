<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="f" uri="/WEB-INF/functions.tld" %>
<c:set var="pageTitle" value="Переводы"/>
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

<h1>Переводы</h1>
<p class="lead">В блокчейн попадают переводы крипты по адресу — как на настоящих биржах: сделки внутри биржи хранятся в обычной базе,
    а в сеть уходят только переводы. Сервер майнит блок раз в минуту. Каждый блок хранит хеш предыдущего, поэтому подмену данных легко заметить.</p>

<form class="panel" method="get" action="${ctx}/blocks">
    <div class="row">
        <div class="field wide">
            <label for="q">Адрес кошелька</label>
            <input id="q" name="q" type="text" spellcheck="false" value="<c:out value='${searchAddress}'/>" placeholder="ceo…">
        </div>
        <button class="btn" type="submit">Найти</button>
    </div>
</form>

<c:if test="${not empty searchAddress}">
  <section class="search-result">
    <h2>Переводы адреса <span class="hash"><c:out value="${searchAddress}"/></span></h2>
    <c:set var="transferList" value="${addressTransfers}"/>
    <c:set var="myAddress" value="${searchAddress}"/>
    <c:set var="selfLabel" value="этот адрес"/>
    <%@ include file="/WEB-INF/jspf/transfers-table.jspf" %>
    <c:remove var="myAddress"/>
    <c:remove var="selfLabel"/>
  </section>
</c:if>

<dl class="stats">
    <div><dt>Блоков в цепочке</dt><dd>${totalBlocks}</dd></div>
    <div><dt>Переводов в процессе</dt><dd>${pendingTransfers}</dd></div>
    <div><dt>Сложность (нулей в хеше)</dt><dd>${difficulty}</dd></div>
</dl>

<div class="panel">
    <button class="btn" id="verify-btn" type="button">Проверить цепочку</button>
    <div class="message" id="verify-result" role="status"></div>
</div>

<c:if test="${not empty pending}">
    <h2>В процессе</h2>
    <c:set var="transferList" value="${pending}"/>
    <%@ include file="/WEB-INF/jspf/transfers-table.jspf" %>
</c:if>

<h2>Блоки с переводами</h2>
<div class="table-wrap">
    <table>
        <thead><tr><th>Блок</th><th>Хеш</th><th>Предыдущий хеш</th><th class="num">Nonce</th><th class="num">Переводов</th><th>Создан</th></tr></thead>
        <tbody>
        <c:forEach var="b" items="${blocksPage.items}">
            <tr>
                <td><a href="${ctx}/blocks/details?id=${b.id}">#${b.id}</a></td>
                <td class="hash" title="${b.hash}">${fn:substring(b.hash, 0, 14)}…</td>
                <td class="hash" title="${b.prevHash}">${fn:substring(b.prevHash, 0, 14)}…</td>
                <td class="num">${b.nonce}</td>
                <td class="num">${b.transfersCount}</td>
                <td><fmt:formatDate value="${b.createdAt}" pattern="dd.MM.yyyy HH:mm"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty blocksPage.items}"><tr><td colspan="6" class="empty">Блоков ещё нет. Первый появится после майнинга.</td></tr></c:if>
        </tbody>
    </table>
</div>
<c:set var="pg" value="${blocksPage}"/>
<c:set var="pgUrl" value="${ctx}/blocks?"/>
<c:if test="${pg.totalPages > 1}">
    <nav class="pager" aria-label="Страницы">
        <c:if test="${pg.page > 1}"><a href="${pgUrl}page=${pg.page - 1}">Назад</a></c:if>
        <span>Страница ${pg.page} из ${pg.totalPages}</span>
        <c:if test="${pg.page < pg.totalPages}"><a href="${pgUrl}page=${pg.page + 1}">Вперёд</a></c:if>
    </nav>
</c:if>

<script src="${ctx}/js/blocks.js?v=jq1" defer></script>
</main>
</body>
</html>
