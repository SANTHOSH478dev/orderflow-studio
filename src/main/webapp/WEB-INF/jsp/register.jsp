<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Create Account" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>

<div class="op-auth-wrapper">
    <div class="card op-auth-card bg-white p-4">
        <div class="card-body">
            <div class="text-center mb-4">
                <h1 class="h4 fw-bold text-primary mb-1">Create OrderFlow Studio Account</h1>
                <p class="text-muted small mb-0">Standard USER role with order management access</p>
            </div>

            <c:if test="${not empty error}">
                <div class="alert alert-danger py-2 small">
                    <c:out value="${error}" />
                </div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/register" class="needs-validation" novalidate>
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">

                <div class="mb-3">
                    <label for="name" class="form-label small fw-semibold">Full Name</label>
                    <input type="text" id="name" name="name" class="form-control" required maxlength="100"
                           value="<c:out value='${nameValue}' />" placeholder="Aarav Sharma">
                    <div class="invalid-feedback">Full name is required.</div>
                </div>

                <div class="mb-3">
                    <label for="email" class="form-label small fw-semibold">Email Address</label>
                    <input type="email" id="email" name="email" class="form-control" required maxlength="150"
                           value="<c:out value='${emailValue}' />" placeholder="aarav@example.com">
                    <div class="invalid-feedback">Please enter a valid email address.</div>
                </div>

                <div class="mb-3">
                    <label for="password" class="form-label small fw-semibold">Password (min 8 chars)</label>
                    <input type="password" id="password" name="password" class="form-control" required minlength="8" maxlength="72">
                    <div class="invalid-feedback">Password must be at least 8 characters.</div>
                </div>

                <div class="mb-3">
                    <label for="confirmPassword" class="form-label small fw-semibold">Confirm Password</label>
                    <input type="password" id="confirmPassword" name="confirmPassword" class="form-control" required minlength="8" maxlength="72">
                    <div class="invalid-feedback">Please confirm your password.</div>
                </div>

                <button type="submit" class="btn btn-primary w-100 fw-semibold py-2">
                    Register
                </button>
            </form>

            <div class="text-center mt-3 small">
                Already have an account?
                <a href="${pageContext.request.contextPath}/login" class="text-decoration-none fw-semibold">
                    Sign In
                </a>
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
