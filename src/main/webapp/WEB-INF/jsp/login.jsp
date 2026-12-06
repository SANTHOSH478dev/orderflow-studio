<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Sign In" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>

<div class="op-auth-wrapper">
    <div class="card op-auth-card bg-white p-4">
        <div class="card-body">
            <div class="text-center mb-4">
                <div class="display-6 text-primary mb-1"><i class="bi bi-activity"></i></div>
                <h1 class="h4 fw-bold text-primary mb-1">OrderFlow Studio</h1>
                <p class="text-muted small mb-0">Order Management &amp; Azure Cloud Monitoring Demo</p>
            </div>

            <c:if test="${param.registered == 'true'}">
                <div class="alert alert-success py-2 small">
                    Account created successfully. Please sign in below.
                </div>
            </c:if>
            <c:if test="${param.loggedOut == 'true'}">
                <div class="alert alert-info py-2 small">
                    You have signed out safely.
                </div>
            </c:if>
            <c:if test="${not empty error}">
                <div class="alert alert-danger py-2 small">
                    <c:out value="${error}" />
                </div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/login" class="needs-validation" novalidate>
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">

                <div class="mb-3">
                    <label for="email" class="form-label small fw-semibold">Email Address</label>
                    <input type="email" id="email" name="email" class="form-control" required
                           value="<c:out value='${emailValue}' />" placeholder="you@example.com">
                    <div class="invalid-feedback">Please enter a valid email address.</div>
                </div>

                <div class="mb-3">
                    <label for="password" class="form-label small fw-semibold">Password</label>
                    <input type="password" id="password" name="password" class="form-control" required
                           placeholder="Enter your password">
                    <div class="invalid-feedback">Password is required.</div>
                </div>

                <button type="submit" class="btn btn-primary w-100 fw-semibold py-2">
                    Sign In
                </button>
            </form>

            <div class="text-center mt-3 small">
                New to OrderFlow Studio?
                <a href="${pageContext.request.contextPath}/register" class="text-decoration-none fw-semibold">
                    Create an account
                </a>
            </div>

            <div class="mt-4 pt-3 border-top small text-muted">
                <strong>Demo note:</strong> Fictional order system for learning &amp; Azure Monitor demos.
                No real payments are processed.
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
