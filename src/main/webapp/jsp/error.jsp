<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="code" value="${requestScope['javax.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Ошибка — CeoCrypto</title>
    <link rel="stylesheet" href="${ctx}/css/style.css?v=6">
</head>
<body>
<header class="top">
    <a class="brand" href="${ctx}/">CeoCrypto</a>
    <nav>
        <a href="${ctx}/market">Рынок</a>
    </nav>
</header>
<main>
    <c:choose>
        <c:when test="${code == 404}">
            <h1>Страница не найдена</h1>
            <p class="lead">Такой страницы нет или у вас нет к ней доступа.</p>
        </c:when>
        <c:when test="${code == 403}">
            <h1>Доступ запрещён</h1>
            <p class="lead">Войдите в аккаунт с нужными правами.</p>
        </c:when>
        <c:otherwise>
            <h1>Что-то пошло не так</h1>
            <p class="lead">На сервере произошла ошибка. Попробуйте ещё раз чуть позже.</p>
        </c:otherwise>
    </c:choose>
    <p><a class="btn" href="${ctx}/market">На главную</a></p>
</main>
</body>
</html>
