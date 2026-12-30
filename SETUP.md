# Goviz 개발 PC 설정

1. Java 21과 MariaDB를 준비합니다. 기존 Goviz DB에는 누락된 006~008 마이그레이션만 순서대로 한 번 적용합니다. 빈 DB라면 먼저 기본 스키마가 포함된 덤프를 복원합니다.
2. `src/main/resources/goviz-local.properties.example`을 같은 폴더의 `goviz-local.properties`로 복사합니다. 이미 파일이 있다면 덮어쓰지 않습니다.
3. DB URL, 사용자명, 비밀번호, 나라장터 API 키, Gmail 계정과 앱 비밀번호를 입력합니다.
4. Eclipse에서 Maven Update Project 후 Tomcat을 Clean / Publish하고 재시작합니다.

웹앱과 수동 수집 도구는 이 파일을 함께 사용합니다. 변경 후 다시 배포합니다. 실제 값은 Git에서 제외되며 새 PC에서는 별도로 입력해야 합니다. 로컬 설정은 평문이고 빌드된 WAR 및 서버 배포 폴더에도 복사되므로 공유하지 않습니다. 운영용 비밀은 배포 환경에서 따로 관리합니다.

서비스 설정 테이블이나 마스터 키는 필요하지 않습니다. 회원 비밀번호는 Java에서 PBKDF2-HMAC-SHA256으로 단방향 처리하며 기존 회원도 그대로 로그인할 수 있습니다.
