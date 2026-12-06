<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="403" />
<c:set var="errorTitle" value="Access Denied" />
<c:set var="defaultMessage" value="You do not have permission to view or modify this resource." />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
