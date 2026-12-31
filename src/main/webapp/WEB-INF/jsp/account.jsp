<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="base" value="${pageContext.request.contextPath}"/>
<c:set var="login" value="${mode eq 'login'}"/>
<c:set var="signup" value="${mode eq 'signup'}"/>
<c:set var="heading" value="${login ? '로그인' : (signup ? '회원가입' : '비밀번호 재설정')}"/>
<!doctype html>
<html lang="ko">
<head>
	<meta charset="utf-8">
	<meta name="viewport" content="width=device-width,initial-scale=1">
	<title>${heading} · Goviz</title>
	<link rel="icon" href="${base}/images/favicon.svg?v=3">
	<link rel="stylesheet" href="${base}/css/goviz.css?v=37">
	<script defer src="${base}/js/loading.js?v=1"></script>
</head>
<body class="auth">
	<main>
		<section class="auth-art">
			<a class="brand" href="${base}/login"><img src="${base}/images/favicon.svg?v=3" alt="">Goviz</a>
			<div>
				<p>발굴부터 종료까지<br>공공사업의 모든 단계</p>
			</div>
			<svg viewBox="0 0 440 300" aria-hidden="true">
				<defs>
					<linearGradient id="glass" x2="0.85" y2="1"><stop stop-color="#fff"/><stop offset="1" stop-color="#bcaaff"/></linearGradient>
					<linearGradient id="edge" x2="0" y2="1"><stop stop-color="#976eff"/><stop offset="1" stop-color="#5930d9"/></linearGradient>
					<g id="pillar"><path fill="url(#glass)" d="m0 0 33 11v93L0 93z"/><path fill="url(#edge)" d="m33 11 17-8v93l-17 8z"/></g>
				</defs>
				<g stroke="none">
					<path fill="#aa93ff" opacity=".25" d="M-50 206 203 114l305 110-253 97z"/>
					<path fill="url(#edge)" d="m58 177 135-52 225 77v19l-137 57-223-82z"/>
					<path fill="url(#glass)" d="m58 177 135-52 225 77-137 57z"/>
					<use href="#pillar" x="326" y="106"/><use href="#pillar" x="281" y="124"/>
					<use href="#pillar" x="93" y="78"/><use href="#pillar" x="148" y="98"/>
					<use href="#pillar" x="203" y="118"/><use href="#pillar" x="258" y="138"/>
					<path fill="url(#edge)" d="m68 60 127-48 207 71v23l-123 54-211-77z"/>
					<path fill="#a788ff" d="m68 60 97-42 121-15 116 80-123 54z"/>
					<path fill="url(#glass)" d="m165 18 121-15 116 80-123 54z"/>
					<path fill="white" d="m68 60 97-42 114 119z"/>
					<ellipse cx="164" cy="61" rx="11" ry="14" fill="#996efa"/>
				</g>
			</svg>
		</section>
		<section class="auth-panel">
			<h1 style="margin-bottom:24px">${heading}</h1>
			<c:if test="${signup}"><p role="status">사내 구성원 전용입니다. 이메일 인증과 가입 신청 후 최고관리자의 승인이 필요합니다.</p></c:if>
			<c:choose>
				<c:when test="${not empty message}"><p role="alert"><c:out value="${message}"/></p></c:when>
				<c:when test="${login and param.error ne null}"><p role="alert">이메일과 비밀번호를 확인해 주세요. 승인된 계정만 로그인할 수 있습니다.</p></c:when>
				<c:when test="${login and param.limited ne null}"><p role="alert">시도가 많습니다. 5분 후 다시 시도해 주세요.</p></c:when>
				<c:when test="${login and param.joined ne null}"><p role="status">가입을 신청했습니다. 최고관리자가 승인한 후 로그인할 수 있습니다.</p></c:when>
				<c:when test="${login and param.changed ne null}"><p role="status">새 비밀번호로 다시 로그인해 주세요.</p></c:when>
			</c:choose>
			<form method="post" action="${base}/${mode}">
				<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
				<label>이메일${verified ? ' · 인증 완료' : ''}
					<input type="email" name="${login ? 'username' : 'email'}" maxlength="254" autocomplete="username" required
						value="<c:out value='${email}'/>" placeholder="name@example.com" ${sent ? 'readonly' : ''}>
				</label>
				<c:if test="${sent and not verified}">
					<div class="code-row">
						<label for="mailCode">인증번호 · 5분 이내</label>
						<button type="submit" form="resendForm">인증번호 재발송</button>
					</div>
					<input id="mailCode" name="code" autocomplete="one-time-code" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" required autofocus placeholder="숫자 8자리">
					<c:if test="${resent}"><small role="status">새 인증번호를 보냈습니다.</small></c:if>
				</c:if>
				<c:if test="${verified}">
					<c:if test="${signup}">
						<label>이름 또는 닉네임<input name="name" autocomplete="nickname" required maxlength="30" placeholder="메뉴에 표시할 이름" value="<c:out value='${displayName}'/>"></label>
					</c:if>
				</c:if>
				<c:if test="${login or verified}">
					<label>${mode eq 'reset' ? '새 비밀번호' : '비밀번호'}
						<input type="password" name="password" autocomplete="${login ? 'current-password' : 'new-password'}"
							required maxlength="128" placeholder="${login ? '비밀번호 입력' : '12~128자'}">
					</label>
					<c:if test="${verified}">
						<label>비밀번호 확인<input type="password" name="confirm" autocomplete="new-password" required maxlength="128" placeholder="비밀번호 다시 입력"></label>
					</c:if>
				</c:if>
				<button class="primary" name="action" value="${verified ? 'finish' : (sent ? 'verify' : 'send')}">${login ? '로그인' : (verified ? (signup ? '가입 신청' : '비밀번호 변경') : (sent ? '인증번호 확인' : '인증번호 받기'))}</button>
			</form>
			<c:if test="${sent and not verified}">
				<form id="resendForm" method="post" action="${base}/${mode}">
					<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
					<input type="hidden" name="email" value="<c:out value='${email}'/>">
					<input type="hidden" name="action" value="resend">
				</form>
			</c:if>
			<div class="auth-links">
				<c:if test="${not login}"><a href="${base}/login">로그인</a></c:if>
				<c:if test="${login}"><a href="${base}/reset">비밀번호 찾기</a></c:if>
				<c:if test="${not signup}"><a href="${base}/signup">회원가입</a></c:if>
				<c:if test="${not empty pageContext.request.userPrincipal}"><a href="${base}/">대시보드</a></c:if>
			</div>
		</section>
	</main>
</body>
</html>
