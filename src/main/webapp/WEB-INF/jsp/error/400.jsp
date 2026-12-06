<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="400" />
<c:set var="errorTitle" value="Bad Request" />
<c:set var="defaultMessage" value="Some submitted fields were missing or invalid. Please check your input and try again." />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
