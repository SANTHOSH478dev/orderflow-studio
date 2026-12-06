<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="errorCode" value="404" />
<c:set var="errorTitle" value="Not Found" />
<c:set var="defaultMessage" value="The requested page or order could not be found." />
<%@ include file="/WEB-INF/jsp/error/error-template.jspf" %>
