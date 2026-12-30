<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko">
	<head>
		<title>goviz | 대시보드</title>
		<%@ include file="common/head.jsp" %>
		<script defer src="${pageContext.request.contextPath}/js/goviz.js?v=29"></script>
		<meta name="csrf" content="${_csrf.token}">
		<script defer src="${pageContext.request.contextPath}/js/discovery.js?v=22"></script>
	</head>

	<body>
		<%@ include file="common/header.jsp" %>
		<div class="workspace">
		<main>
			<div class="title">
				<h1></h1>
				<div class="actions">
					<time></time>
					<button id="refresh" title="화면 새로고침" aria-label="화면 새로고침"><svg viewBox="0 0 24 24"><path d="M21 4v6h-6M3 20v-6h6M4 9a8.5 8.5 0 0 1 15-3l2 4M3 14l2 4a8.5 8.5 0 0 0 15-3"/></svg></button>
				</div>
			</div>
			<div id="error" role="alert"  hidden></div>
			<div id="noticePage">
				<div id="dashboard">

					<section id="metrics"></section>
					<div class="panels">

						<section>
							<div class="head">
								<h2>공고 추이 <small>최근 7일</small></h2>
								<div class="legend"><i></i>전체 공고 <i></i>웹 공고</div>
							</div>
							<div id="chart"></div>
						</section>

						<section>
							<div class="head">
								<h2>마감 임박</h2>
								<a href="#bids/soon">전체 보기 →</a>
							</div>
							<div id="deadlines"></div>
						</section>
					</div>
				</div>

				<section id="search" hidden>

					<form id="noticeForm">
						<label>검색어<input name="q" type="search" placeholder="사업명, 기관, 계획·규격·공고번호">
						</label>
						<label>발주 예정 월<input type="month" name="month"></label>
						<label>사업 분야<select name="category">
								<option value="">IT 전체</option>
								<option value="웹">웹·홈페이지</option>
								<option value="정보화">정보화사업 표시</option>
								<option>기타 IT</option>
							</select>
						</label>
						<label>업무 유형<select name="work">
								<option value="">전체</option>
								<option value="maintenance">운영·유지보수</option>
								<option value="development">개발·구축</option>
								<option value="upgrade">개편·고도화</option>
							</select>
						</label>
						<label>공고 상태<select name="status">
								<option value="">전체</option>
								<option>진행</option>
								<option>마감</option>
								<option>취소</option>
								<option>마감일 미정</option>
							</select>
						</label>
						<label>마감일<select name="due">
								<option value="">전체</option>
								<option value="3">3일 이내</option>
								<option value="7">7일 이내</option>
							</select>
						</label>
						<button type="button" id="filterToggle" aria-expanded="false" aria-controls="noticeForm">상세 필터</button>
						<button type="reset">초기화</button><button
							class="primary">검색</button>
					</form>
					<details><summary>단계 표시 안내</summary>단계별 버튼을 누르면 상세 정보를 볼 수 있습니다. ‘연결 추정’은 사업명·기관·금액이 일치한 경우입니다. ‘AI 추정’은 같은 기관의 사업명 유사도와 예산을 비교한 결과입니다. — 표시는 연결 정보가 없다는 뜻입니다.</details>
				</section>

				<section>
					<div class="head">
						<h2 id="listTitle" aria-live="polite"></h2>
						<div id="more">
							<span>
								<a href="#bids/web" id="webLink">웹 공고</a>
								<a href="#bids/fit">전체 보기 →</a></span>
						</div>
						<select id="sort" aria-label="정렬">
							<option value="due">진행 · 마감일순</option>
							<option value="new">최신순</option>
							<option value="price">예산 높은순</option>
						</select>
					</div>
					<div class="table-responsive">
						<table id="resultTable">
							<thead>
								<tr>
									<th>분류</th>
									<th>공고명</th>
									<th>공고기관</th>
									<th>배정예산 (원)</th>
									<th>상태</th>
									<th>입찰마감</th>
								</tr>
							</thead>
							<tbody></tbody>
						</table>
					</div>
					<div id="pages" role="group" aria-label="사업 목록 페이지"></div>
				</section>
			</div>
			<%@ include file="filters.jsp" %>
		</main>
		</div>
		<dialog id="noticeModal" aria-labelledby="detailHeading">
			<div class="head">
				<h2 id="detailHeading">입찰공고 상세</h2>
				<button type="button" id="closeDetail" aria-label="닫기"><svg viewBox="0 0 24 24"><path d="m6 6 12 12M18 6 6 18"/></svg></button>
			</div>
			<div id="detail"></div>
		</dialog>
	</body>
</html>
