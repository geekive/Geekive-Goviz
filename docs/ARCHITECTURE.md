# GOVIZ 구조

Java 21과 Spring Boot 4.1.4 기반의 Spring MVC 애플리케이션이다. Maven으로 WAR를 만들고 외장 Tomcat 11에 배포한다. 아래 Java 경로는 `src/main/java/com/geekive/goviz` 기준이다.

## 화면에서 서버까지

| 사용자 동작 | 요청과 처리 위치 |
| --- | --- |
| 홈 열기 | `GET /` → HomeController → MenuMapper와 AccountStore → home.jsp |
| 대시보드·사업발굴·상세 조회 | `GET /notices/dashboard`, `/notices`, `/notices/detail` → NoticeController → NoticeMapper |
| 발주계획 조회 | `GET /plans` → PlanController → PlanMapper |
| 수집 규칙 확인·변경 | `/filters`, `/filters/preview`, `/filters/delete` → FilterController → FilterMapper. 접근 조건은 SecurityConfig 참조 |
| 관심사업 등록·해제 | `POST /notices/favorite` → FavoriteController → FavoriteService. 저장 목록은 `GET /notices?stage=all&favorite=true` |
| 마이페이지 | `GET/POST /account/favorite-mail` → SettingsController → SettingsMapper → `USER`의 유형별 수신 설정과 전체 수신 여부(하나 이상 켜짐) |
| 서비스 설정 | `GET/POST /settings/collection` → SettingsController → SettingsMapper → `SERVICE_SETTING`. 관리자 UID를 확인한다. |
| 프로필·비밀번호 | `GET /account/photo`, `POST /account/profile`, `POST /account/password` → ProfileController → ProfileMapper, ProfilePhotos, AccountStore |
| 사내 관리 | `/office/company`, `/office/credentials`, `/office/performance`, `/office/members` → OfficeController → OfficeMapper |
| AI 추천 기준 | `GET/POST /office/prompt` → PromptController → PromptService → PromptMapper |
| 로그인 이력 확인 | `GET /account/logins` → LoginHistoryController → LoginHistory |

JSP는 `src/main/webapp/WEB-INF/jsp`에 있다. 공통 영역은 `common`에 두며 `home.jsp`가 주요 화면을 구성한다. `src/main/resources/static`의 `css/goviz.css`와 로컬 Pretendard 글꼴을 사용한다.

- `js/loading.js`는 요청이 지연될 때 콘텐츠 중앙에 공통 스피너를 표시한다.
- `js/profile.js`와 `js/settings.js`는 계정과 알림·수집 설정을 담당한다.
- `js/office.js`와 `js/recommendation.js`는 회사·회원 관리와 추천 조건 편집을 담당한다.
- `js/layout.js`는 공통 레이아웃과 메뉴 동작을 처리한다.
- `js/goviz.js`는 대시보드, 목록, 상세, 관심사업 표시를 담당한다.
- `js/discovery.js`는 수집·분류 규칙 편집과 미리보기를 담당한다.

## 수집과 연결

1. `collect/NoticeScheduler`가 `COLLECTION_ENABLED`와 `LAST_SLOT`을 조건으로 한 번의 UPDATE로 실행권을 얻는다. 실행권을 받은 서버가 한국 시간 08시·13시·18시에 전날과 당일의 용역 입찰공고와 발주계획을 조회한다.
2. FilterRules는 COLLECTION_FILTER에서 활성 규칙을 가져와 일반 수집 시 수집 제외를 사업 분야보다 우선한다. 업무 유형과 보류 규칙은 수집을 유발하지 않는다. 공식 번호를 통한 연계 보완은 유지한다. 미리보기와 목록은 동일한 MyBatis 분류 SQL과 바인딩한 패턴을 쓴다.
3. `CollectionStore`와 매퍼가 `BID_NOTICE`, `ORDER_PLAN`에 일괄 저장·갱신한다. `PreSpecCollector`는 기존 계획에 뒤늦게 연결되는 사전규격도 확인한다.
4. `LinkCollector`가 공고 연결 근거를 보완하고 `BusinessLinker`가 원천 번호를 보존하면서 사업 단위로 정리한다. `SpecModel`은 공식 연결 사례를 이용해 후보를 추정한다. `PRE_SPEC`, `PLAN_SPEC_EVIDENCE`, `SPEC_PREDICTION`, `BUSINESS` 관련 쿼리는 매퍼 XML에서 확인한다.
5. 수집이 끝나면 `FavoriteService.notifyChanges`를 호출한다. 별도 점검은 기본 08시 30분·13시 30분·18시 30분에 실행한다.

## 회사 및 회원 관리

- `HomeController`에서 권한별 메뉴를 필터링하고 `office.jsp`와 `office.js`에서 회사 정보, 보유 자격, 실적 및 회원을 관리한다. `OfficeController`는 매 요청마다 관리 권한을 확인하고 `OfficeMapper`가 수정 전 버전을 비교한다.
- `SERVICE_SETTING.ADMIN_UID`가 유일한 최고관리자다. `USER.MEMBER_ROLE`은 ADMIN 또는 USER다. 회원 변경 쿼리는 최고관리자를 제외하고 상태와 인증 버전을 검사한다. 승인 및 정지 해제 시 일반 사용자로 시작한다.
- 신규 계정은 PENDING이며 ACTIVE만 로그인할 수 있다. SUSPENDED와 REJECTED는 접근을 차단한다. 역할과 상태 변경은 인증 버전을 높이고 다음 요청에서 기존 세션을 종료한다. 이메일 인증 및 비밀번호 재설정은 승인과 독립적이다.

## 회사 추천 프롬프트

최고관리자와 관리자가 `/office/prompt`에서 추천 설정을 조회하고 저장한다. `SERVICE_SETTING`의 `RECOMMENDATION_PROMPT`는 추가 문구를, `RECOMMENDATION_OPTIONS`는 분류별 선택 항목(selected), 직접 추가한 목록(custom), 삭제한 기본 항목(removed)을 JSON으로 보관한다. 기존 데이터에서 removed가 없으면 빈 목록으로 처리한다. 저장 시 행을 잠그고 읽어 온 원본과 비교해 동시 편집 충돌을 방지한다.

`PromptService.forAnalysis()`는 저장된 선택값을 분류별로 정리하고 마지막에 추가 문구를 붙인다. 체크하지 않은 항목은 제외한다. API를 호출하지 않는다.

## 저장과 인증

- MariaDB를 사용한다. `mapper` 인터페이스와 `src/main/resources/mapper` XML을 함께 확인한다. 메뉴는 `MENU`에서 활성 항목을 정렬해 읽는다. AccountStore, LoginHistory, FavoriteService에는 JdbcTemplate 쿼리도 있다.
- `USER`의 회원을 기준으로 `FAVORITE`를 관리한다. `FAVORITE_ALERT`는 계정과 이벤트 키별로 처리 상태를 저장한다. 등록 시 이미 보이는 규격·공고는 기준 상태로 기록한다. 마감 알림 키에는 마감 시각도 들어간다.
- `StageAlert`는 사전규격 공개, 입찰공고 등록, 마감일 3일 전부터의 알림을 판정한다. 취소되거나 마감된 공고는 공고·마감 알림에서 제외한다.
- Spring Security와 Spring Session JDBC를 사용한다. 세션 테이블은 `SPRING_SESSION`과 `SPRING_SESSION_ATTRIBUTES`이며 자동 생성이 꺼져 있다. 유휴 만료는 30분, 만료 세션 정리는 5분 간격이다. `LOGIN_HISTORY`는 최근 30건을 표시하고 매일 한국 시간 03시 15분에 90일이 지난 기록을 지운다.

실제 설정 파일과 배포 절차는 [SETUP.md](../SETUP.md)를 참고한다. 이 문서의 테이블 목록은 코드 탐색용이며 운영 스키마 검증 결과를 의미하지 않는다.

## 사업발굴 분류

NoticeMapper.xml의 classification은 사업 분야와 업무 유형을 각각 복수 판정한다. PreSpecMapper.pendingClassification은 현재 입력과 완료 버전을 비교한다. [분류와 AI 연동 계약](CLASSIFICATION.md)을 참고한다.
