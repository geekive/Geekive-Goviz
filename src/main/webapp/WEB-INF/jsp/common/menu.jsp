<%@ page pageEncoding="UTF-8" %>
<svg style="display:none" xmlns="http://www.w3.org/2000/svg">
	<symbol id="grid" viewBox="0 0 24 24"><path d="M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z"/></symbol>
	<symbol id="find" viewBox="0 0 24 24"><circle cx="10" cy="10" r="7"/><path d="m15 15 6 6"/></symbol>
</svg>

<nav id="navigation" aria-label="주 메뉴">
	<c:forEach var="m" items="${menus}">
		<c:if test="${m.code eq 'mypage'}">
			<c:set var="profileMenu" value="${m}"/>
		</c:if>
		<c:if test="${m.code ne 'mypage'}">
			<div class="branch" data-uid="<c:out value='${m.id}'/>" data-parent="<c:out value='${m.parent}'/>">
				<c:choose>
					<c:when test="${empty m.route}">
						<button class="nav-link menu-group" type="button" aria-expanded="false" aria-controls="group-${m.id}">
							<c:choose>
								<c:when test="${m.code eq 'office'}"><svg viewBox="0 0 24 24"><path d="M3 21h18M5 21V4q0-1 1-1h9v18m0-13h4v13M8 7h3m-3 4h3m-3 4h3"/></svg></c:when>
								<c:when test="${m.code eq 'system'}"><svg viewBox="0 0 24 24"><path d="M12 3 4 6v6q0 5 8 9 8-4 8-9V6zM9 12l2 2 4-5"/></svg></c:when>
								<c:otherwise><svg viewBox="0 0 24 24"><path d="M3 6q0-2 2-2h5l3 3h6q2 0 2 2v9q0 2-2 2H5q-2 0-2-2z"/></svg></c:otherwise>
							</c:choose>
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
								<c:when test="${m.code eq 'settings'}"><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3.4"/><path d="m10 2-.6 2.1-2 .9-2.1-.8-2 3.5 1.6 1.6v5.4l-1.6 1.6 2 3.5 2.1-.8 2 .9L10 22h4l.6-2.1 2-.9 2.1.8 2-3.5-1.6-1.6V9.3l1.6-1.6-2-3.5-2.1.8-2-.9L14 2Z"/></svg></c:when>
								<c:otherwise><svg viewBox="0 0 24 24"><path d="M3 7h3m5 0h10M3 17h10m5 0h3M11 7a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0m7 10a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0"/></svg></c:otherwise>
							</c:choose>
							<span><c:out value="${m.label}"/></span>
						</a>
					</c:otherwise>
				</c:choose>
			</div>
		</c:if>
	</c:forEach>
</nav>
