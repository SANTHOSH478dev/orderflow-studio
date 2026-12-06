<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="409" />
<c:set var="errorTitle" value="Invalid Status Update" />
<c:set var="defaultMessage" value="The requested order status transition is not allowed in the current state." />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
