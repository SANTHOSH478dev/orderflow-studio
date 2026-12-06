<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Orders" />
<%@ include file="/WEB-INF/jsp/includes/head.jspf" %>
<%@ include file="/WEB-INF/jsp/includes/sidebar.jspf" %>

<div class="op-card p-3 mb-4">
    <form method="get" action="${pageContext.request.contextPath}/orders" class="row g-2 align-items-end">
        <div class="col-md-4">
            <label for="orderId" class="form-label small fw-semibold">Search by Order ID</label>
            <input type="number" min="1" id="orderId" name="orderId" class="form-control form-control-sm"
                   value="<c:out value='${searchOrderId}' />" placeholder="e.g. 1001">
        </div>
        <div class="col-md-4">
            <label for="status" class="form-label small fw-semibold">Filter by Status</label>
            <select id="status" name="status" class="form-select form-select-sm">
                <option value="">All Statuses</option>
                <c:forEach var="st" items="${statuses}">
                    <option value="<c:out value='${st}' />" ${selectedStatus == st.name() ? 'selected' : ''}>
                        <c:out value="${st}" />
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="col-md-4 d-flex gap-2">
            <button type="submit" class="btn btn-primary btn-sm">
                <i class="bi bi-search me-1"></i>Apply
            </button>
            <a href="${pageContext.request.contextPath}/orders" class="btn btn-outline-secondary btn-sm">Reset</a>
            <a href="${pageContext.request.contextPath}/orders/create" class="btn btn-success btn-sm ms-auto">
                <i class="bi bi-plus-lg me-1"></i>Create Order
            </a>
        </div>
    </form>
</div>

<div class="op-card p-3">
    <div class="d-flex justify-content-between align-items-center mb-2 small text-muted">
        <span>Showing <c:out value="${pagedResult.items.size()}" /> of <c:out value="${pagedResult.totalElements}" /> orders</span>
        <span>Page <c:out value="${pagedResult.page}" /> of <c:out value="${pagedResult.totalPages == 0 ? 1 : pagedResult.totalPages}" /></span>
    </div>

    <div class="table-responsive">
        <table class="table table-hover align-middle mb-0 small">
            <thead class="table-light">
            <tr>
                <th>Order ID</th>
                <th>Customer</th>
                <th>Product</th>
                <th>Qty</th>
                <th>Total Amount</th>
                <th>Status</th>
                <th>Owner</th>
                <th>Created</th>
                <th class="text-end">Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty pagedResult.items}">
                    <tr>
                        <td colspan="9" class="text-center text-muted py-4">No orders match your criteria.</td>
                    </tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="order" items="${pagedResult.items}">
                        <tr>
                            <td class="fw-semibold">#<c:out value="${order.id}" /></td>
                            <td><c:out value="${order.customerName}" /></td>
                            <td><c:out value="${order.productName}" /></td>
                            <td><c:out value="${order.quantity}" /></td>
                            <td>$<fmt:formatNumber value="${order.totalAmount}" type="number" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td>
                                <span class="badge badge-status status-<c:out value='${order.status}' />">
                                    <c:out value="${order.status}" />
                                </span>
                            </td>
                            <td><c:out value="${order.createdByName}" /></td>
                            <td><c:out value="${order.createdAtFormatted}" /></td>
                            <td class="text-end">
                                <a href="${pageContext.request.contextPath}/orders/view?id=${order.id}"
                                   class="btn btn-outline-primary btn-sm">View / Manage</a>
                            </td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>

    <c:if test="${pagedResult.totalPages > 1}">
        <nav class="mt-3" aria-label="Orders pagination">
            <ul class="pagination pagination-sm justify-content-end mb-0">
                <li class="page-item ${!pagedResult.hasPrevious ? 'disabled' : ''}">
                    <c:url var="prevUrl" value="/orders">
                        <c:param name="page" value="${pagedResult.page - 1}" />
                        <c:param name="size" value="${pagedResult.size}" />
                        <c:if test="${not empty selectedStatus}"><c:param name="status" value="${selectedStatus}" /></c:if>
                        <c:if test="${not empty searchOrderId}"><c:param name="orderId" value="${searchOrderId}" /></c:if>
                    </c:url>
                    <a class="page-link" href="<c:out value='${prevUrl}' />">Previous</a>
                </li>

                <c:forEach var="p" begin="1" end="${pagedResult.totalPages}">
                    <c:url var="pageUrl" value="/orders">
                        <c:param name="page" value="${p}" />
                        <c:param name="size" value="${pagedResult.size}" />
                        <c:if test="${not empty selectedStatus}"><c:param name="status" value="${selectedStatus}" /></c:if>
                        <c:if test="${not empty searchOrderId}"><c:param name="orderId" value="${searchOrderId}" /></c:if>
                    </c:url>
                    <li class="page-item ${p == pagedResult.page ? 'active' : ''}">
                        <a class="page-link" href="<c:out value='${pageUrl}' />"><c:out value="${p}" /></a>
                    </li>
                </c:forEach>

                <li class="page-item ${!pagedResult.hasNext ? 'disabled' : ''}">
                    <c:url var="nextUrl" value="/orders">
                        <c:param name="page" value="${pagedResult.page + 1}" />
                        <c:param name="size" value="${pagedResult.size}" />
                        <c:if test="${not empty selectedStatus}"><c:param name="status" value="${selectedStatus}" /></c:if>
                        <c:if test="${not empty searchOrderId}"><c:param name="orderId" value="${searchOrderId}" /></c:if>
                    </c:url>
                    <a class="page-link" href="<c:out value='${nextUrl}' />">Next</a>
                </li>
            </ul>
        </nav>
    </c:if>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
