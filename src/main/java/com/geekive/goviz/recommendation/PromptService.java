package com.geekive.goviz.recommendation;

import java.text.Normalizer;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import com.geekive.goviz.mapper.PromptMapper;

@Service
public class PromptService {
	public record Group(String key, String label, List<String> items) {
		Group(String key, String label, String... items) { this(key, label, List.of(items)); }
	}

	public static final List<Group> GROUPS = List.of(
		new Group("technology", "보유 기술", "Java", "Spring", "Spring Boot", "전자정부프레임워크", "JSP", "JavaScript",
				"TypeScript", "Vue.js", "React", "Node.js", "Python", "PHP", ".NET"),
		new Group("environment", "DB·운영 환경", "Oracle", "MariaDB", "MySQL", "PostgreSQL", "MS SQL Server", "Linux",
				"Windows Server", "Apache", "Nginx", "Tomcat", "Docker", "클라우드"),
		new Group("target", "선호 사업 분야", "홈페이지", "통합 포털", "CMS", "업무 시스템", "공공데이터", "모바일 웹", "모바일 앱", "교육 플랫폼"),
		new Group("work", "선호 업무", "신규 구축", "운영·유지보수", "기능 개선", "고도화", "통합·개편", "API 연계", "웹 접근성 개선", "데이터 이관"),
		new Group("client", "선호 발주기관", "중앙행정기관", "지방자치단체", "공공기관", "교육기관", "연구기관", "지방공기업"),
		new Group("location", "선호 근무 방식", "비상주", "부분 상주", "상주", "정기 방문", "원격 근무"),
		new Group("budget", "선호 사업금액", "5천만 원 미만", "5천만 원 이상 1억 원 미만", "1억 원 이상 3억 원 미만",
				"3억 원 이상 5억 원 미만", "5억 원 이상"),
		new Group("avoid", "기피 조건", "장비 납품 중심", "네트워크 운영", "보안 관제", "24시간 대응", "상시 상주", "특정 상용 솔루션 필수", "디자인 중심")
	);

	public record Choice(List<String> selected, List<String> custom, List<String> removed) {
		public Choice {
			// 기존 저장 데이터에는 기본 항목 삭제 목록이 없다.
			if (removed == null) removed = List.of();
		}
		public Choice(List<String> selected, List<String> custom) {
			this(selected, custom, List.of());
		}
	}
	public record Settings(String content, Map<String, Choice> options) {}
	private final PromptMapper mapper;
	private final JsonMapper json = JsonMapper.builder().build();

	public PromptService(PromptMapper mapper) {
		this.mapper = mapper;
	}

	private Settings decode(PromptMapper.Stored row) {
		return new Settings(row.content(), json.readValue(row.optionsJson(), new TypeReference<Map<String,Choice>>() {}));
	}

	public Settings read() {
		return decode(mapper.read());
	}

	private static void require(boolean valid) {
		if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
	}

	private static String key(String value) {
		return Normalizer.normalize(value, Normalizer.Form.NFKC).strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	private static Settings validate(Settings data) {
		require(data != null && data.content() != null && data.content().length() <= 10000
			&& data.content().indexOf(0) < 0 && data.options() != null);
		Map<String,Choice> options = new LinkedHashMap<>();
		for (Group group : GROUPS) {
			if (!data.options().containsKey(group.key())) continue;
			Choice choice = data.options().get(group.key());
			require(choice != null && choice.custom() != null && choice.selected() != null && choice.custom().size() <= 50);
			Set<String> known = new HashSet<>();
			require(choice.removed().size() <= group.items().size()
				&& choice.removed().stream().allMatch(item -> item != null && group.items().contains(item))
				&& new HashSet<>(choice.removed()).size() == choice.removed().size());
			List<String> available = new ArrayList<>(group.items());
			available.removeAll(choice.removed());
			for (String item : available) known.add(key(item));
			for (String item : choice.custom()) {
				require(item != null && !item.isBlank() && item.length() <= 60 && item.equals(item.strip())
					&& item.codePoints().noneMatch(Character::isISOControl) && known.add(key(item)));
				available.add(item);
			}
			require(choice.selected().size() <= available.size() && available.containsAll(choice.selected())
				&& new HashSet<>(choice.selected()).size() == choice.selected().size());
			options.put(group.key(), new Choice(available.stream().filter(choice.selected()::contains).toList(), choice.custom(), choice.removed()));
		}
		require(options.size() == data.options().size());
		return new Settings(data.content().strip(), options);
	}

	@Transactional
	public Settings save(Settings original, Settings changes) {
		Settings next = validate(changes);
		Settings current = decode(mapper.lock());
		if (current.equals(next)) return current;
		if (!current.equals(original)) throw new ResponseStatusException(HttpStatus.CONFLICT);
		mapper.save(new PromptMapper.Stored(next.content(), json.writeValueAsString(next.options())));
		return next;
	}

	// 분석 직전에 호출한다. 미선택 항목과 회사에서 등록만 해 둔 옵션은 전달하지 않는다.
	public String forAnalysis() {
		Settings data = read();
		StringJoiner lines = new StringJoiner("\n");
		for (Group group : GROUPS) {
			Choice choice = data.options().get(group.key());
			if (choice != null && !choice.selected().isEmpty())
				lines.add("[" + group.label() + "] " + String.join(", ", choice.selected()));
		}
		if (lines.length() > 0)
			lines.add("보유 기술과 선호·기피 조건은 추천 우선순위에 활용하세요. 미선택 항목은 판단을 유보하고 입찰 자격과 구분하세요.");
		if (!data.content().isBlank()) lines.add("[추가 판단 기준]\n" + data.content());
		return lines.toString();
	}
}
