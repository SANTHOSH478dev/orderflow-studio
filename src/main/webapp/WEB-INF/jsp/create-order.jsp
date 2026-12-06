<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Create Order" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>
<%@ include file="/WEB-INF/jsp/includes/sidebar.jspf" %>

<div class="row justify-content-center">
    <div class="col-lg-7">
        <div class="op-card p-4">
            <h2 class="h5 fw-semibold mb-1">New Demonstration Order</h2>
            <p class="text-muted small mb-3">Creates an order in <code>CREATED</code> status with an initial audit history entry.</p>

            <c:if test="${not empty error}">
                <div class="alert alert-danger py-2 small">
                    <c:out value="${error}" />
                </div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/orders/create" class="needs-validation" novalidate>
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">

                <div class="mb-3">
                    <label for="customerName" class="form-label small fw-semibold">Customer Name (Demo Label)</label>
                    <input type="text" id="customerName" name="customerName" class="form-control" required maxlength="120"
                           value="<c:out value='${customerNameValue}' />" placeholder="Contoso Demo Retail">
                    <div class="invalid-feedback">Customer name is required.</div>
                </div>

                <div class="mb-3">
                    <label for="productName" class="form-label small fw-semibold">Product Name</label>
                    <input type="text" id="productName" name="productName" class="form-control" required maxlength="150"
                           value="<c:out value='${productNameValue}' />" placeholder="Cloud Telemetry Kit">
                    <div class="invalid-feedback">Product name is required.</div>
                </div>

                <div class="row g-3 mb-4">
                    <div class="col-md-6">
                        <label for="quantity" class="form-label small fw-semibold">Quantity</label>
                        <input type="number" id="quantity" name="quantity" class="form-control" required min="1" max="100000"
                               value="<c:out value='${quantityValue}' />" placeholder="1">
                        <div class="invalid-feedback">Quantity must be at least 1.</div>
                    </div>
                    <div class="col-md-6">
                        <label for="totalAmount" class="form-label small fw-semibold">Total Amount (USD)</label>
                        <input type="number" id="totalAmount" name="totalAmount" class="form-control" required min="0" step="0.01"
                               value="<c:out value='${totalAmountValue}' />" placeholder="199.99">
                        <div class="invalid-feedback">Total amount must be 0.00 or higher.</div>
                    </div>
                </div>

                <div class="d-flex gap-2">
                    <button type="submit" class="btn btn-primary fw-semibold">
                        <i class="bi bi-check2-circle me-1"></i>Create Order
                    </button>
                    <a href="${pageContext.request.contextPath}/orders" class="btn btn-outline-secondary">Cancel</a>
                </div>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
