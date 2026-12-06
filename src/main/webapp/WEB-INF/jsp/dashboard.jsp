<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Dashboard" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>
<%@ include file="/WEB-INF/jsp/includes/sidebar.jspf" %>

<div class="row g-3 mb-4">
    <div class="col-sm-6 col-xl-3">
        <div class="op-card op-stat-card p-3 h-100">
            <div class="text-muted small fw-semibold text-uppercase">Total Orders</div>
            <div class="op-stat-value text-primary mt-1"><c:out value="${summary.totalOrders}" /></div>
            <div class="small text-muted mt-1">
                <c:out value="${sessionScope.currentUser.admin ? 'All system orders' : 'Your orders'}" />
            </div>
        </div>
    </div>
    <div class="col-sm-6 col-xl-3">
        <div class="op-card op-stat-card pending p-3 h-100">
            <div class="text-muted small fw-semibold text-uppercase">Pending Orders</div>
            <div class="op-stat-value text-warning mt-1"><c:out value="${summary.pendingOrders}" /></div>
            <div class="small text-muted mt-1">Created, Processing &amp; Shipped</div>
        </div>
    </div>
    <div class="col-sm-6 col-xl-3">
        <div class="op-card op-stat-card completed p-3 h-100">
            <div class="text-muted small fw-semibold text-uppercase">Completed</div>
            <div class="op-stat-value text-success mt-1"><c:out value="${summary.completedOrders}" /></div>
            <div class="small text-muted mt-1">Delivered orders</div>
        </div>
    </div>
    <div class="col-sm-6 col-xl-3">
        <div class="op-card op-stat-card cancelled p-3 h-100">
            <div class="text-muted small fw-semibold text-uppercase">Cancelled</div>
            <div class="op-stat-value text-danger mt-1"><c:out value="${summary.cancelledOrders}" /></div>
            <div class="small text-muted mt-1">Final cancelled state</div>
        </div>
    </div>
</div>

<div class="row g-4 mb-4">
    <div class="col-lg-5">
        <div class="op-card p-3 h-100">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h2 class="h6 fw-semibold mb-0">Order Status Breakdown</h2>
                <a href="${pageContext.request.contextPath}/orders" class="small text-decoration-none">View all</a>
            </div>
            <canvas id="orderStatusChart"
                    data-created="<c:out value='${summary.createdCount}' />"
                    data-processing="<c:out value='${summary.processingCount}' />"
                    data-shipped="<c:out value='${summary.shippedCount}' />"
                    data-delivered="<c:out value='${summary.deliveredCount}' />"
                    data-cancelled="<c:out value='${summary.cancelledOrders}' />"
                    height="220"></canvas>
        </div>
    </div>

    <div class="col-lg-7">
        <div class="op-card p-3 h-100">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h2 class="h6 fw-semibold mb-0">Recent Orders</h2>
                <a href="${pageContext.request.contextPath}/orders/create" class="btn btn-primary btn-sm">
                    <i class="bi bi-plus-lg me-1"></i>New Order
                </a>
            </div>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0 small">
                    <thead class="table-light">
                    <tr>
                        <th>ID</th>
                        <th>Customer</th>
                        <th>Product</th>
                        <th>Total</th>
                        <th>Status</th>
                        <th></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty summary.recentOrders}">
                            <tr>
                                <td colspan="6" class="text-center text-muted py-4">No orders yet.</td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="order" items="${summary.recentOrders}">
                                <tr>
                                    <td class="fw-semibold">#<c:out value="${order.id}" /></td>
                                    <td><c:out value="${order.customerName}" /></td>
                                    <td><c:out value="${order.productName}" /></td>
                                    <td>$<fmt:formatNumber value="${order.totalAmount}" type="number" minFractionDigits="2" maxFractionDigits="2" /></td>
                                    <td>
                                        <span class="badge badge-status status-<c:out value='${order.status}' />">
                                            <c:out value="${order.status}" />
                                        </span>
                                    </td>
                                    <td class="text-end">
                                        <a href="${pageContext.request.contextPath}/orders/view?id=${order.id}"
                                           class="btn btn-outline-primary btn-sm">Details</a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<c:if test="${applicationScope['orderpulse.demoMode'] && sessionScope.currentUser.admin}">
    <div id="azureDemoPanel" class="op-card p-3 border-primary-subtle">
        <div class="d-flex justify-content-between align-items-center mb-2">
            <h2 class="h6 fw-semibold mb-0 text-primary">
                <i class="bi bi-cloud-check me-2"></i>Azure Monitor Telemetry Demo Triggers (DEMO_MODE=true)
            </h2>
            <span class="badge text-bg-warning">Demo Active</span>
        </div>
        <p class="small text-muted mb-3">
            Trigger live requests, exceptions, latency, and custom business events to inspect in Azure Application Insights.
        </p>
        <div class="d-flex flex-wrap gap-2 mb-3">
            <button type="button" class="btn btn-success btn-sm"
                    data-demo-method="POST"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/order-success">
                1. Order Success
            </button>
            <button type="button" class="btn btn-warning btn-sm"
                    data-demo-method="POST"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/order-validation-error">
                2. Validation Error (400)
            </button>
            <button type="button" class="btn btn-secondary btn-sm"
                    data-demo-method="GET"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/invalid-order">
                3. Invalid Order ID (404)
            </button>
            <button type="button" class="btn btn-danger btn-sm"
                    data-demo-method="GET"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/exception">
                4. Simulated Exception (500)
            </button>
            <button type="button" class="btn btn-info btn-sm text-white"
                    data-demo-method="GET"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/slow?delayMs=2500">
                5. Slow Request (2.5s)
            </button>
            <button type="button" class="btn btn-dark btn-sm"
                    data-demo-method="GET"
                    data-demo-url="${pageContext.request.contextPath}/api/demo/db-failure">
                6. DB Failure (503)
            </button>
        </div>
        <pre id="demoResultOutput" class="bg-light border rounded p-2 small mb-0">Click a trigger above to view the response.</pre>
    </div>
</c:if>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
