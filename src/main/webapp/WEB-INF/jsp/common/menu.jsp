<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<svg style="display:none" xmlns="http://www.w3.org/2000/svg">
	<symbol id="grid" viewBox="0 0 24 24"><path d="M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z"/></symbol>
	<symbol id="find" viewBox="0 0 24 24"><circle cx="10" cy="10" r="7"/><path d="m15 15 6 6"/></symbol>
</svg>

<nav id="navigation" aria-label="주 메뉴">
	<c:forEach var="m" items="${menus}">
		<div class="branch" data-uid="<c:out value='${m.id}'/>" data-parent="<c:out value='${m.parent}'/>">
			<c:choose>
				<c:when test="${empty m.route}">
					<button class="nav-link menu-group" type="button" aria-expanded="false" aria-controls="group-${m.id}">
						<svg viewBox="0 0 24 24"><path d="M3 6q0-2 2-2h5l3 3h6q2 0 2 2v9q0 2-2 2H5q-2 0-2-2z"/></svg>
						<span><c:out value="${m.label}"/></span>
						<svg class="chevron" viewBox="0 0 24 24"><path d="m6 9 6 6 6-6"/></svg>
					</button>
					<div class="sub-menu" id="group-${m.id}" hidden></div>
				</c:when>
				<c:otherwise>
					<a class="nav-link" href="<c:out value='${m.route}'/>">
						<c:choose>
							<c:when test="${m.code eq 'home'}"><svg><use href="#grid"/></svg></c:when>
							<c:when test="${m.code eq 'discovery'}"><svg><use href="#find"/></svg></c:when>
							<c:otherwise><svg viewBox="0 0 24 24"><path d="M3 7h3m5 0h10M3 17h10m5 0h3M11 7a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0m7 10a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0"/></svg></c:otherwise>
						</c:choose>
						<span><c:out value="${m.label}"/></span>
					</a>
				</c:otherwise>
			</c:choose>
		</div>
	</c:forEach>
</nav>
