<%@ page pageEncoding="UTF-8" %>
<section id="filtersPage" hidden>
	<div class="discovery-panel">
		<h2 id="editHeading">수집 단어 등록</h2>

		<form id="ruleForm">
			<input type="hidden" name="id" value="0">
			<label>구분<select name="type">
					<option value="WEB">웹 포함</option>
					<option value="IT">IT 포함</option>
					<option value="EXCLUDE">제외</option>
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
		</form>
		<p>웹 포함 → 제외 → IT 포함 순으로 판정합니다. 일치하는 단어가 없으면 입찰공고의 정보화사업 표시를 확인합니다.</p>
		<p>발주계획과 입찰공고 모두 다음 수집부터 적용합니다. 이미 저장된 데이터는 유지합니다.</p>
	</div>
	<div id="ruleFeedback" role="status" hidden></div>

	<form id="tryRule">
		<strong>수집 테스트</strong>
		<input
			name="title" maxlength="1000" required
			placeholder="예시 사업명 또는 공고명">
		<label>
			<input type="checkbox" name="info" value="true"> 정보화사업</label>
		<button>판정 확인</button>
		<output id="decision"></output>
	</form>
	<div class="head">
		<div id="ruleTabs"></div>
		<input type="search" id="ruleSearch"
			aria-label="등록 단어 검색"
			class="form-control form-control-sm w-auto"
			placeholder="등록 단어 검색">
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
