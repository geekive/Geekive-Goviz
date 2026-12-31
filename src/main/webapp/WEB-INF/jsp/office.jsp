<%@ page pageEncoding="UTF-8" %>
<section id="officePage" hidden aria-label="사내 관리">
	<div class="office-message" role="status"></div>
	<button type="button" id="officeRetry" hidden>다시 불러오기</button>
	<form data-office="company" class="office-card" hidden>
		<div class="office-heading"><h2>기본 정보</h2><small>* 필수 항목</small></div>
		<div class="office-fields">
			<label>회사명 *<input name="name" required maxlength="100" autocomplete="organization"></label>
			<label>사업자등록번호<input name="businessNo" maxlength="12" inputmode="numeric" placeholder="000-00-00000" pattern="[0-9]{3}-?[0-9]{2}-?[0-9]{5}"></label>
			<label>대표자명<input name="ceo" maxlength="50"></label>
			<label>설립일<input name="founded" type="date"></label>
			<label class="office-wide">본사 소재지<input name="address" maxlength="200" placeholder="도로명 주소 및 상세 주소"></label>
		</div>
		<div class="office-heading"><h2>기업 현황</h2></div>
		<div class="office-fields">
			<label>기업 규모<select name="size"><option value="">선택</option><option>소상공인</option><option>소기업</option><option>중기업</option><option>중견기업</option><option>대기업</option><option>기타</option></select></label>
			<label>상시 근로자 수 (명)<input name="headcount" type="number" min="0" max="2147483647"></label>
			<label>연간 매출액 (원)<input name="sales" type="number" min="0" max="999999999999999"></label>
			<label>신용평가등급<input name="grade" maxlength="25" placeholder="예시  BB+"></label>
		</div>
		<div class="office-actions"><button type="button" data-cancel>변경 취소</button><button class="primary">저장</button></div>
	</form>
	<form data-office="credentials" class="office-card" hidden>
		<div class="office-heading"><h2>자격 및 인증 등록</h2><small>* 필수 항목</small></div>
		<div class="office-fields">
			<label>구분 *<select name="kind" required><option>업종·면허</option><option>기업 확인서</option><option>직접생산확인</option><option>기술 인증</option><option>기타</option></select></label>
			<label>자격·인증명 *<input name="title" required maxlength="120" placeholder="예시  정보시스템유지관리서비스"></label>
			<label>업종 코드 또는 세부품명번호<input name="code" maxlength="40"></label>
			<label>발급기관<input name="issuer" maxlength="100"></label>
			<label class="office-wide">등록·인증번호<input name="certNo" maxlength="80"></label>
			<label>발급일<input name="issued" type="date"></label>
			<label>만료일<input name="expires" type="date"></label>
		</div>
		<div class="office-actions"><button type="button" data-cancel>취소</button><button class="primary">저장</button></div>
	</form>
	<form data-office="performance" class="office-card" hidden>
		<div class="office-heading"><h2>사업 실적 등록</h2><small>* 필수 항목</small></div>
		<div class="office-fields">
			<label class="office-wide">사업명 *<input name="title" required maxlength="160"></label>
			<label>발주기관 *<input name="client" required maxlength="100"></label>
			<label>업무 유형<select name="workType"><option value="">선택</option><option>개발·구축</option><option>운영·유지보수</option><option>고도화</option><option>컨설팅</option><option>기타</option></select></label>
			<label class="office-wide">계약금액 (원) *<input name="amount" type="number" required min="0" max="999999999999999"></label>
			<label>시작일<input name="started" type="date"></label>
			<label>완료일 *<input name="completed" type="date" required></label>
		</div>
		<div class="office-actions"><button type="button" data-cancel>취소</button><button class="primary">저장</button></div>
	</form>
	<section id="officeList" class="office-card" hidden>
		<div class="office-heading">
			<h2 id="officeCount"></h2>
			<c:if test="${admin}">
				<select id="memberFilter" aria-label="회원 상태" hidden>
					<option value="">전체 회원</option><option value="PENDING">승인 대기</option><option value="ACTIVE">사용 중</option>
					<option value="SUSPENDED">이용 정지</option><option value="REJECTED">승인 거절</option>
				</select>
			</c:if>
			<button type="button" id="officeAdd" hidden></button>
		</div>
		<div id="officeRows"></div>
	</section>
</section>
