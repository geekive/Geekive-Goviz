# Goviz 실행 설정

Java 21과 MariaDB를 사용합니다. 빈 DB라면 별도로 보관한 최신 Goviz 덤프를 복원합니다. 기존 DB에서 계정 테이블 이름이 `GOVIZ_ACCOUNT`라면 `USER`로 변경합니다.

## 새 PC에서 시작하기

1. `src/main/resources/goviz.properties_template`을 같은 폴더에 `goviz.properties_local`로 복사합니다. 이미 설정한 파일은 덮어쓰지 마세요.
2. 복사본에 MariaDB URL, 사용자명, 비밀번호, 나라장터 API 키, Gmail 계정과 앱 비밀번호를 입력합니다. 기존 PC의 `goviz-local.properties`가 있으면 그 내용을 사용할 수 있습니다.
3. 완성한 개발용 파일의 전체 내용을 `goviz.properties`에 복사합니다. 웹앱과 수동 도구가 이 파일을 읽습니다.
4. Eclipse에서 Maven Update Project 후 Tomcat을 Clean / Publish하고 재시작합니다.

## 환경 전환

공통 설정은 `application.properties` 하나로 유지합니다. 운영용은 빈 템플릿을 `goviz.properties_operation`으로 복사한 뒤 운영 설정을 입력하고 마지막 INFO 로그 설정의 주석을 해제합니다.

환경을 바꿀 때는 `goviz.properties_local` 또는 `goviz.properties_operation`의 **전체 내용**으로 `goviz.properties`를 교체하고 다시 빌드 및 배포합니다. 실행 전 DB 주소를 확인하세요. 환경별 파일은 자동 선택되지 않습니다.

## 공개 범위

`application.properties`와 `goviz.properties_template`만 Git에 공개합니다. 실행용과 개발·운영용 파일은 Git에서 제외됩니다. 실제 값은 공개 파일에 입력하지 마세요. Maven 빌드에는 실행용 설정이 평문으로 포함되므로 WAR와 서버 배포 폴더를 공개하지 마세요.
