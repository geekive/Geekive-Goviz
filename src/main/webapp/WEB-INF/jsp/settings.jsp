<%@ page pageEncoding="UTF-8" %>
<c:if test="${admin}">
	<section class="preferences" id="settings" hidden aria-label="서비스 설정" data-endpoint="settings/collection">
		<section class="preference-group">
			<h2>데이터 수집 <small>서비스 전체</small></h2>
			<div class="preference-line">
				<div>
					<h3 id="collectionLabel">나라장터 자동 수집</h3>
					<p id="collectionHelp">발주계획, 사전규격, 입찰공고를 수집하고 사업별로 연결합니다.</p>
					<p>변경 사항은 다음 예약부터 적용됩니다. 이미 시작한 수집은 계속됩니다.</p>
				</div>
				<button class="preference-switch" type="button" role="switch" aria-checked="false" aria-labelledby="collectionLabel" aria-describedby="collectionHelp" disabled>
					<span>확인 중</span><i aria-hidden="true"></i>
				</button>
			</div>
			<div class="preference-note">
				<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>
				매일 08:00 · 13:00 · 18:00 (한국 시간)
			</div>
		</section>
		<p class="preferences-help">수집을 꺼도 기존 사업을 조회할 수 있고, 저장된 공고의 마감 알림은 개인 설정에 따라 발송됩니다.</p>
	</section>
</c:if>
