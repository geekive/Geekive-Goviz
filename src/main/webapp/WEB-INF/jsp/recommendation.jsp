<%@ page pageEncoding="UTF-8" %>
<section id="recommendationPage" hidden aria-label="AI 사업 추천 설정">
	<section class="office-card rec-options">
		<div class="office-heading">
			<h2>사업 추천 기준</h2>
			<div class="rec-tools">
				<span id="recTotal" aria-live="polite"></span>
				<button type="button" id="recManage" aria-pressed="false" aria-controls="recGroups" disabled>항목 관리</button>
			</div>
		</div>
		<p id="recHint" hidden>삭제할 항목을 누르세요. 다시 누르면 취소되고, 하단에서 저장하면 선택한 추천 조건에서도 삭제됩니다.</p>
		<div id="recGroups"></div>
	</section>
	<section class="office-card">
		<div class="office-heading">
			<h2><label for="recText">회사 맞춤형 프롬프트</label></h2>
			<button id="recTemplate" type="button" disabled>기본 템플릿 적용</button>
		</div>
		<p>위에서 선택한 조건에 더해 우선순위나 예외 사항을 적어 주세요. 선택 항목만으로도 저장할 수 있습니다.</p>
		<textarea id="recText" maxlength="10000" rows="7" aria-describedby="recCount" disabled placeholder="예를 들어, 장기 유지보수로 이어질 수 있으면 선호 금액보다 작은 사업도 검토해 주세요."></textarea>
		<div class="office-actions">
			<span id="recStatus" role="status"></span>
			<button id="recRetry" type="button" hidden>최신 설정 불러오기</button>
			<span id="recCount"></span>
			<button id="recSave" type="button" disabled>저장</button>
		</div>
	</section>
	<template id="recDefault">[가장 중요하게 보는 조건]
여러 조건 중 우선순위를 높일 기준을 적어 주세요.

[우리 회사의 강점]
선택한 기술을 실제로 활용한 경험이나 차별점을 적어 주세요.

[투입 인력과 일정]
투입 가능한 인원, 기간, 착수 가능 시점 등을 적어 주세요.

[제외할 조건과 예외]
반드시 제외할 조건과 예외적으로 검토할 상황을 적어 주세요.</template>
</section>
