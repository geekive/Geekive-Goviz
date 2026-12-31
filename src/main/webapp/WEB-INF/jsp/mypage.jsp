<%@ page pageEncoding="UTF-8" %>
<section class="preferences" id="mypage" hidden aria-label="마이페이지" data-endpoint="account/favorite-mail">
	<div class="profile-line">
		<img class="avatar" src="${pageContext.request.contextPath}/account/photo" alt="">
		<div><h2 data-profile-name><c:out value="${displayName}"/></h2><p><c:out value="${email}"/></p></div>
		<button class="edit-profile" type="button" aria-controls="profileEditor" aria-expanded="false">프로필 수정</button>
	</div>
	<form method="post" action="${pageContext.request.contextPath}/account/profile" enctype="multipart/form-data" id="profileEditor" class="profile-editor" hidden>
		<div class="photo-edit">
			<img id="photoPreview" alt="프로필 사진 미리보기" src="${pageContext.request.contextPath}/images/avatar.svg">
			<div>
				<input type="file" name="photo" id="photoFile" accept="image/jpeg,image/png" hidden>
				<button type="button" id="pickPhoto">사진 선택</button>
				<button type="button" id="removePhoto">기본 이미지로 변경</button>
				<p>JPG, PNG · 최대 5MB · 가운데를 정사각형으로 잘라 저장합니다.</p>
			</div>
		</div>
		<label>이름 또는 닉네임<input name="name" autocomplete="nickname" required maxlength="30"></label>
		<div role="alert"></div>
		<div class="edit-actions"><button type="button" data-cancel>취소</button><button class="primary">저장</button></div>
	</form>
	<section class="preference-group">
		<div class="mail-heading">
			<h2>관심사업 이메일 알림</h2>
			<div class="mail-bulk" role="group" aria-label="관심사업 알림 일괄 변경">
				<button type="button" data-all="true" disabled>전체 켜기</button>
				<button type="button" data-all="false" disabled>전체 끄기</button>
			</div>
		</div>
		<div class="preference-line">
			<div>
				<h3 id="specLabel">사전규격 공개</h3>
				<p id="specHelp">관심사업의 사전규격이 공개되면 알려드립니다.</p>
			</div>
			<button class="preference-switch" type="button" role="switch" data-topic="spec" aria-checked="false" aria-labelledby="specLabel" aria-describedby="specHelp" disabled>
				<span>확인 중</span><i aria-hidden="true"></i>
			</button>
		</div>
		<div class="preference-line">
			<div>
				<h3 id="bidLabel">입찰공고 등록</h3>
				<p id="bidHelp">관심사업에 새 입찰공고가 등록되면 알려드립니다.</p>
			</div>
			<button class="preference-switch" type="button" role="switch" data-topic="bid" aria-checked="false" aria-labelledby="bidLabel" aria-describedby="bidHelp" disabled>
				<span>확인 중</span><i aria-hidden="true"></i>
			</button>
		</div>
		<div class="preference-line">
			<div>
				<h3 id="dueLabel">입찰 마감 임박</h3>
				<p id="dueHelp">마감 3일 전부터 마감 전까지 한 번 알려드립니다.</p>
			</div>
			<button class="preference-switch" type="button" role="switch" data-topic="due" aria-checked="false" aria-labelledby="dueLabel" aria-describedby="dueHelp" disabled>
				<span>확인 중</span><i aria-hidden="true"></i>
			</button>
		</div>
		<div class="preference-note"><a href="#favorites">내 관심사업 보기 <span aria-hidden="true">→</span></a></div>
	</section>
	<section class="preference-group">
		<h2>계정 보안</h2>
		<button type="button" class="profile-action" id="profileHistory" aria-haspopup="dialog">로그인 이력 <span>최근 30건 <b aria-hidden="true">›</b></span></button>
		<button class="profile-action" type="button" aria-controls="passwordEditor" aria-expanded="false">비밀번호 변경 <b aria-hidden="true">›</b></button>
		<form method="post" action="${pageContext.request.contextPath}/account/password" id="passwordEditor" class="profile-editor" hidden>
			<input type="hidden" name="username" autocomplete="username" value="<c:out value='${email}'/>">
			<label>현재 비밀번호<input type="password" name="current" autocomplete="current-password" required maxlength="128"></label>
			<label>새 비밀번호<input type="password" name="password" autocomplete="new-password" placeholder="12~128자" required minlength="12" maxlength="128"></label>
			<label>새 비밀번호 확인<input type="password" name="confirm" autocomplete="new-password" required maxlength="128"></label>
			<p>변경 후 다른 기기에서는 다시 로그인해야 합니다.</p>
			<div role="alert"></div>
			<div class="edit-actions"><button type="button" data-cancel>취소</button><button class="primary">비밀번호 변경</button></div>
		</form>
		<p class="password-status" role="status"></p>
	</section>
</section>
