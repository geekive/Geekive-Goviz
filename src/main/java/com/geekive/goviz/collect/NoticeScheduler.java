package com.geekive.goviz.collect;

import com.geekive.goviz.mapper.SettingsMapper;

import java.time.LocalDate;
import java.time.ZoneId;

import com.geekive.goviz.favorite.FavoriteService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class NoticeScheduler {

	private static final Logger		log		= LoggerFactory.getLogger(NoticeScheduler.class);
	private static final String		ZONE	= "Asia/Seoul";
	private final SettingsMapper settings;
	private final FavoriteService favorites;
	private final LinkCollector			links;
	private final BusinessLinker		linker;
	private final PreSpecCollector		specs;
	private final CollectionStore	store;
	private final String			key;

	public NoticeScheduler(CollectionStore store, PreSpecCollector specs,
			LinkCollector links, BusinessLinker linker, FavoriteService favorites, SettingsMapper settings,
			@Value("${goviz.service-key}") String key) {
		this.favorites = favorites;
		this.settings = settings;
		this.store = store;
		this.links = links;
		this.linker = linker;
		this.specs = specs;
		this.key = key;
	}

	@Scheduled(cron = "${goviz.collection.cron}", zone = ZONE)
	public void collect() {
		if (key.isBlank()) {
			log.error("나라장터 인증키가 없어 수집을 건너뜁니다.");
			return;
		}
		var now = java.time.ZonedDateTime.now(ZoneId.of(ZONE));
		if (settings.claimCollection(now.toEpochSecond() / 60) != 1) return;
		LocalDate today = now.toLocalDate();

		for (LocalDate day : new LocalDate[] { today.minusDays(1), today }) {
			try {
				int count = NoticeCollector.collectDay(store, key, day);
				log.info("나라장터 용역 공고 수집 완료: {} {}건 (갱신 포함)", day, count);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} catch (Exception e) {
				// 요청 URL에 인증키가 포함되므로 예외 본문은 남기지 않는다.
				log.error("나라장터 용역 공고 수집 실패: {} {}", day, e.getClass().getSimpleName());
			}
			try {
				int count = PlanCollector.collectDay(store, key, day);
				log.info("발주계획 수집 완료: {} {}건 (갱신 포함)", day, count);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} catch (Exception e) {
				log.error("발주계획 수집 실패: {} {}", day, e.getClass().getSimpleName());
			}
		}

		// 신규 발주계획이 없는 날에도 기존 계획에 뒤늦게 공개된 규격을 찾는다.
		try {
			int count = specs.refresh(key);
			log.info("발주계획 사전규격 확인 완료: {}건 (갱신 포함)", count);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		} catch (Exception e) {
			log.error("사전규격 확인 실패: {}", e.getClass().getSimpleName());
		}

		// 실행당 서비스별 상한을 두고 아직 확인하지 못한 공고부터 처리한다.
		try {
			links.refresh(key, 200);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		} catch (Exception e) {
			log.error("공고 역조회 실패: {}", e.getClass().getSimpleName());
		}
		linker.reconcile();
		favorites.notifyChanges();
	}
}
