<%@ page pageEncoding="UTF-8" %>
<header class="mobile-bar">
	<button id="menu" aria-controls="sidebar" aria-expanded="false" aria-label="메뉴 펼치기">
		<svg viewBox="0 0 24 24"><path d="M3 6h18M3 12h18M3 18h18"/></svg>
	</button>
	<a class="brand" href="#home"><img src="${pageContext.request.contextPath}/images/favicon.svg?v=3" alt="">Goviz</a>
</header>
<div id="shade" hidden></div>
<aside id="sidebar" aria-label="메뉴">
	<div class="top">
		<a class="brand" href="#home" aria-label="Goviz 홈">
			<img src="${pageContext.request.contextPath}/images/favicon.svg?v=3" alt=""><span>Goviz</span>
		</a>
		<button id="closeMenu" aria-controls="navigation" aria-label="메뉴 접기" title="메뉴 접기">
			<svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="M10 4v16m6-11-3 3 3 3"/></svg>
		</button>
	</div>
	<%@ include file="menu.jsp" %>
	<details class="account">
		<summary class="team" aria-label="내 계정">
			<img class="avatar" src="${pageContext.request.contextPath}/account/photo" alt="">
			<div><b data-profile-name><c:out value="${displayName}"/></b><small>공공사업 관리</small></div>
			<svg viewBox="0 0 24 24"><path d="m6 15 6-6 6 6"/></svg>
		</summary>
		<div class="account-actions">
			<c:if test="${not empty profileMenu}">
				<a href="<c:out value='${profileMenu.route}'/>"><c:out value="${profileMenu.label}"/></a>
			</c:if>
			<form method="post" action="${pageContext.request.contextPath}/logout">
				<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
				<button>로그아웃</button>
			</form>
		</div>
	</details>
</aside>
