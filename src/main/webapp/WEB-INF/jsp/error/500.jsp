<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="500" />
<c:set var="errorTitle" value="Something Went Wrong" />
<c:set var="defaultMessage" value="An unexpected server error occurred. Details have been recorded in the server logs." />
<c:remove var="errorMessage" />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
