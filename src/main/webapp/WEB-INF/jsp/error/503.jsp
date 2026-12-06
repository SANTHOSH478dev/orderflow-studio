<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="503" />
<c:set var="errorTitle" value="Service Temporarily Unavailable" />
<c:set var="defaultMessage" value="The database or a backing dependency is temporarily unavailable. Please try again shortly." />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
