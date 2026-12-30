<%@ page pageEncoding="UTF-8" %>
<section id="plansPage" hidden>

	<form id="planSearch">
		<label>검색어<input name="q" type="search" placeholder="사업명, 발주기관, 발주계획번호">
		</label>
		<label>발주 예정 월<input type="month" name="month">
		</label>
		<button type="reset">초기화</button>
		<button>검색</button>
	</form>
	<div>
		<h2 id="planCount">발주계획</h2><small>게시일 최신순</small>
	</div>
	<div>
		<table>
			<thead>
				<tr>
					<th>발주 예정</th>
					<th>사업명 / 발주계획번호</th>
					<th>발주기관</th>
					<th>발주금액 (원)</th>
					<th>계약방법</th>
					<th>사전규격 / 첨부</th>
					<th>게시일</th>
				</tr>
			</thead>
			<tbody id="planRows"></tbody>
		</table>
	</div>
	<p>최근 사전규격 기준입니다. ‘공개 추정’은 사업명·기관·금액이 일치하는 경우이며,
		첨부는 규격서 링크 수입니다. 제안요청서 포함 여부는 원문 확인이 필요합니다.</p>
	<div id="planPages"></div>
</section>
