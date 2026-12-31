# Goviz 실행 설정

Java 21, Maven, 외장 Tomcat 11을 사용한다. 모든 PC에서 같은 MariaDB를 사용하므로 새 PC에서 DB를 생성하거나 과거 덤프를 복원하지 않는다.

## 프로필 사진 저장

`goviz.upload.root`는 공통 기본값으로 `${user.home}/goviz/upload`를 사용한다. 환경마다 실제 `goviz.properties`에서 덮어쓴다. Windows 경로는 슬래시로 구분한다. Tomcat 실행 계정에 읽기와 쓰기를 허용하고 웹 공개 경로와 배포 폴더 밖에 둔다.

사진은 `accounts/avatars/{분산키}/{계정 UID}/profile.jpg`에 저장한다. 이름은 공용 DB에 저장되지만 사진 파일은 실행 환경마다 독립적이다. 여러 서버에서 사진을 공유하려면 같은 영구 저장소를 연결한다. 배포나 이전 시 사진 폴더도 별도로 백업한다.

## 처음 실행할 때

1. `src/main/resources/goviz.properties`가 없을 때만 같은 폴더에서 `goviz.properties_template`을 복사해 `goviz.properties`로 저장한다. 기존 파일은 덮어쓰지 않는다.
2. `goviz.properties`에 MariaDB JDBC URL, 사용자명, 비밀번호, 나라장터 API 키, Gmail 계정과 앱 비밀번호를 입력하고 `goviz.upload.root`를 확인한다. 앱 비밀번호의 구분 공백은 제거한다.
3. 웹앱과 수동 도구는 이 파일 하나를 읽는다. Eclipse에서 Maven 프로젝트를 갱신하고 외장 Tomcat에 배포한다. 연결 대상과 스케줄 동작을 먼저 확인한다.

## 예약 작업과 설정

- 마이페이지에서 각 사용자가 관심사업 이메일을 설정한다. 사전규격 공개, 입찰공고 등록, 마감 임박의 세 항목을 따로 또는 한꺼번에 변경한다. 신규 회원은 세 항목 모두 켜져 있다. 계정 인증 메일은 영향을 받지 않는다.
- 서비스 설정에서 관리자만 전체 자동 수집을 켜고 끈다. 이미 시작된 수집은 계속된다. 여러 서버가 같은 분에 실행될 경우 한 서버만 수집을 시작한다. 이전 버전의 서버는 이 제한을 따르지 않으므로 함께 실행하지 않는다.
- 수집은 매일 한국 시간 08시, 13시, 18시에 실행된다. 관심사업 알림은 수집 완료 후와 08시 30분, 13시 30분, 18시 30분에 확인한다. 예약 시각에 앱이 실행 중이어야 한다.
- 검증 환경에서는 JVM 옵션 `-Dgoviz.collection.cron=- -Dgoviz.favorite.cron=-`을 함께 적용한다. 로그인 이력과 세션 정리는 별도로 실행되므로 테스트는 격리한다.

## 데이터베이스 전제 조건

기존 스키마에 `USER`의 `FAVORITE_MAIL_ENABLED`, `SPEC_MAIL_ENABLED`, `BID_MAIL_ENABLED`, `DUE_MAIL_ENABLED` 컬럼과 `SERVICE_SETTING`의 단일 행(`SETTING_ID=1`, `ADMIN_UID`, `COLLECTION_ENABLED`, `LAST_SLOT`), `MENU`의 `mypage` 및 `settings` 경로가 필요하다. 최고관리자는 회원 UID로 지정한다.

공유 DB의 `USER.MEMBER_STATUS`와 `USER.MEMBER_ROLE`, `COMPANY`, `COMPANY_CREDENTIAL`, `COMPANY_PERFORMANCE` 및 회사·시스템 관리 메뉴를 사용한다. 기존 최고관리자 계정은 ACTIVE 상태여야 한다. 신규 가입은 PENDING이며 최고관리자가 시스템 관리의 회원 관리 화면에서 승인한다. 승인 검사가 없는 이전 버전은 함께 실행하지 않는다.

Spring Session JDBC의 `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`와 `LOGIN_HISTORY`를 사용한다. 앱은 세션 테이블을 자동 생성하지 않는다. 유휴 만료는 30분이며 재배포 후 로그인 유지에는 해당 브라우저의 쿠키와 DB 세션이 필요하다.

회사 추천 기준은 `SERVICE_SETTING`의 `RECOMMENDATION_OPTIONS`(JSON)와 `RECOMMENDATION_PROMPT`(TEXT)에 저장한다. 두 항목 모두 비어 있는 상태로 시작할 수 있다.

## 공개 범위

설정 파일 중 `application.properties`와 빈 `goviz.properties_template`만 Git에 공개한다. 실제 설정은 각 PC에서 별도로 관리한다. WAR와 Tomcat 배포 폴더에도 실제 설정이 포함되므로 공유하지 않는다.
