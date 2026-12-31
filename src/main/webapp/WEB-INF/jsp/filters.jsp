<%@ page pageEncoding="UTF-8" %>
<section id="filtersPage" hidden>
	<div class="discovery-panel">
		<h2 id="editHeading">키워드 등록</h2>

		<form id="ruleForm">
			<input type="hidden" name="id" value="0">
			<label>구분<select name="type">
					<optgroup label="사업 분야">
						<option value="WEB">웹·홈페이지</option>
						<option value="WEB_HINT">업무 시스템 (웹 추정)</option>
						<option value="BUSINESS">업무 시스템</option>
						<option value="MOBILE">모바일·앱</option>
						<option value="DATA">AI·데이터</option>
						<option value="CLOUD">클라우드·인프라</option>
						<option value="SECURITY">정보보안</option>
						<option value="OTHER">기타 IT</option>
					</optgroup>
					<optgroup label="업무 유형">
						<option value="MAINTAIN">운영·유지보수</option>
						<option value="BUILD">개발·구축</option>
						<option value="UPGRADE">개편·고도화</option>
						<option value="CONSULT">컨설팅·감리</option>
					</optgroup>
					<optgroup label="수집 제외">
						<option value="EXCLUDE">수집 제외</option>
					</optgroup>
					<optgroup label="분류 보류">
						<option value="REVIEW">분류 보류</option>
					</optgroup>
				</select>
			</label>
			<label>검색 단어<input
				name="keyword" required maxlength="80"
				placeholder="단어 또는 문구 입력"
				class="form-control form-control-sm mt-1">
			</label>
			<label>일치 방식<select name="mode">
					<option value="CONTAINS">부분 일치</option>
					<option value="WORD">독립 단어</option>
				</select>
			</label>
			<label>사용 여부<select name="enabled">
					<option value="true">사용</option>
					<option value="false">중지</option>
				</select>
			</label>
			<button type="reset">초기화</button>
			<button class="primary" id="ruleSave">등록</button>
			<details id="ruleExceptions">
				<summary>앞뒤 예외 설정</summary>
				<div>
					<label>바로 앞에 오면 제외<input name="skipPrefix" maxlength="160" placeholder="예시  재, 확대, 확장"></label>
					<label>바로 뒤에 오면 제외<input name="skipSuffix" maxlength="160" placeholder="예시  센터"></label>
				</div>
			</details>
		</form>
		<p id="ruleGuide"></p>
		<p>수집 기준은 다음 수집부터, 분류는 다음 조회부터 적용됩니다.</p>
	</div>
	<div id="ruleFeedback" role="status" hidden></div>

	<form id="tryRule">
		<strong>수집·분류 미리보기</strong>
		<input
			name="title" maxlength="1000" required
			placeholder="예시 사업명 또는 공고명">
		<button>판정 확인</button>
		<output id="decision"></output>
	</form>
	<div class="head">
		<div id="ruleTabs"></div>
		<div class="rule-query"><select id="ruleScope" aria-label="세부 분류"></select>
		<input type="search" id="ruleSearch"
			aria-label="등록 단어 검색"
			class="form-control form-control-sm w-auto"
			placeholder="등록 단어 검색"></div>
	</div>
	<div class="table-responsive">
		<table>
			<thead>
				<tr>
					<th>구분</th>
					<th>검색 단어</th>
					<th>일치 방식</th>
					<th>상태</th>
					<th>관리</th>
				</tr>
			</thead>
			<tbody id="ruleRows"></tbody>
		</table>
	</div>
	<div id="rulePages" role="group" aria-label="필터 목록 페이지"></div>
</section>
