<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Order Details" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>
<%@ include file="/WEB-INF/jsp/includes/sidebar.jspf" %>

<div class="mb-3">
    <a href="${pageContext.request.contextPath}/orders" class="btn btn-outline-secondary btn-sm">
        <i class="bi bi-arrow-left me-1"></i>Back to Orders
    </a>
</div>

<c:if test="${param.msg == 'created'}">
    <div class="alert alert-success py-2 small">Order created successfully.</div>
</c:if>
<c:if test="${param.msg == 'updated'}">
    <div class="alert alert-success py-2 small">Order details updated successfully.</div>
</c:if>
<c:if test="${param.msg == 'statusUpdated'}">
    <div class="alert alert-success py-2 small">Order status updated and recorded in history.</div>
</c:if>
<c:if test="${param.msg == 'cancelled'}">
    <div class="alert alert-warning py-2 small">Order has been cancelled.</div>
</c:if>
<c:if test="${not empty error}">
    <div class="alert alert-danger py-2 small"><c:out value="${error}" /></div>
</c:if>

<div class="row g-4">
    <div class="col-lg-7">
        <div class="op-card p-4 mb-4">
            <div class="d-flex justify-content-between align-items-start mb-3">
                <div>
                    <h2 class="h5 fw-bold mb-1">Order #<c:out value="${order.id}" /></h2>
                    <div class="small text-muted">
                        Created by <c:out value="${order.createdByName}" /> on <c:out value="${order.createdAtFormatted}" />
                    </div>
                </div>
                <span class="badge badge-status status-<c:out value='${order.status}' /> fs-6">
                    <c:out value="${order.status}" />
                </span>
            </div>

            <div class="row g-3 small mb-3">
                <div class="col-sm-6">
                    <div class="text-muted">Customer Name</div>
                    <div class="fw-semibold"><c:out value="${order.customerName}" /></div>
                </div>
                <div class="col-sm-6">
                    <div class="text-muted">Product Name</div>
                    <div class="fw-semibold"><c:out value="${order.productName}" /></div>
                </div>
                <div class="col-sm-4">
                    <div class="text-muted">Quantity</div>
                    <div class="fw-semibold"><c:out value="${order.quantity}" /></div>
                </div>
                <div class="col-sm-4">
                    <div class="text-muted">Total Amount</div>
                    <div class="fw-semibold">$<fmt:formatNumber value="${order.totalAmount}" type="number" minFractionDigits="2" maxFractionDigits="2" /></div>
                </div>
                <div class="col-sm-4">
                    <div class="text-muted">Last Updated</div>
                    <div class="fw-semibold"><c:out value="${order.updatedAtFormatted}" /></div>
                </div>
            </div>

            <c:if test="${order.status.name() == 'CREATED' || order.status.name() == 'PROCESSING'}">
                <hr>
                <h3 class="h6 fw-semibold mb-3">Edit Order Details</h3>
                <form method="post" action="${pageContext.request.contextPath}/orders/edit" class="needs-validation" novalidate>
                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">
                    <input type="hidden" name="id" value="<c:out value='${order.id}' />">

                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="customerName" class="form-label small fw-semibold">Customer Name</label>
                            <input type="text" id="customerName" name="customerName" class="form-control form-control-sm"
                                   required maxlength="120" value="<c:out value='${order.customerName}' />">
                        </div>
                        <div class="col-md-6">
                            <label for="productName" class="form-label small fw-semibold">Product Name</label>
                            <input type="text" id="productName" name="productName" class="form-control form-control-sm"
                                   required maxlength="150" value="<c:out value='${order.productName}' />">
                        </div>
                        <div class="col-md-6">
                            <label for="quantity" class="form-label small fw-semibold">Quantity</label>
                            <input type="number" id="quantity" name="quantity" class="form-control form-control-sm"
                                   required min="1" max="100000" value="<c:out value='${order.quantity}' />">
                        </div>
                        <div class="col-md-6">
                            <label for="totalAmount" class="form-label small fw-semibold">Total Amount ($)</label>
                            <input type="number" id="totalAmount" name="totalAmount" class="form-control form-control-sm"
                                   required min="0" step="0.01" value="<c:out value='${order.totalAmount}' />">
                        </div>
                    </div>
                    <button type="submit" class="btn btn-primary btn-sm">Save Changes</button>
                </form>
            </c:if>
        </div>

        <div class="op-card p-4">
            <h3 class="h6 fw-semibold mb-3">Status Actions</h3>
            <c:choose>
                <c:when test="${order.status['final']}">
                    <p class="small text-muted mb-0">
                        This order is in a final state (<strong><c:out value="${order.status}" /></strong>) and cannot transition further.
                    </p>
                </c:when>
                <c:otherwise>
                    <div class="d-flex flex-wrap gap-2">
                        <c:if test="${sessionScope.currentUser.admin}">
                            <c:forEach var="nextStatus" items="${allowedNextStatuses}">
                                <c:if test="${nextStatus.name() != 'CANCELLED'}">
                                    <form method="post" action="${pageContext.request.contextPath}/orders/status" class="m-0">
                                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="id" value="<c:out value='${order.id}' />">
                                        <input type="hidden" name="status" value="<c:out value='${nextStatus}' />">
                                        <button type="submit" class="btn btn-outline-primary btn-sm">
                                            Move to <c:out value="${nextStatus}" />
                                        </button>
                                    </form>
                                </c:if>
                            </c:forEach>
                        </c:if>

                        <c:if test="${order.status.name() == 'CREATED' || order.status.name() == 'PROCESSING'}">
                            <form method="post" action="${pageContext.request.contextPath}/orders/cancel"
                                  data-confirm="Cancel order #<c:out value='${order.id}' />? This cannot be undone." class="m-0">
                                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">
                                <input type="hidden" name="id" value="<c:out value='${order.id}' />">
                                <button type="submit" class="btn btn-outline-danger btn-sm">
                                    Cancel Order
                                </button>
                            </form>
                        </c:if>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="col-lg-5">
        <div class="op-card p-4 h-100">
            <h3 class="h6 fw-semibold mb-3">Status History</h3>
            <ul class="op-timeline small">
                <c:forEach var="entry" items="${history}">
                    <li class="op-timeline-item">
                        <div class="fw-semibold">
                            <c:choose>
                                <c:when test="${entry.oldStatus == null}">
                                    Order <span class="badge badge-status status-CREATED">CREATED</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-status status-<c:out value='${entry.oldStatus}' />">
                                        <c:out value="${entry.oldStatus}" />
                                    </span>
                                    &rarr;
                                    <span class="badge badge-status status-<c:out value='${entry.newStatus}' />">
                                        <c:out value="${entry.newStatus}" />
                                    </span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <div class="text-muted mt-1">
                            By <c:out value="${entry.changedByName}" /> &middot; <c:out value="${entry.changedAtFormatted}" />
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
