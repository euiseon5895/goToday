# GoToday — 전시회 · 팝업스토어 예매 및 관리 플랫폼

**GoToday**는 전시회와 팝업스토어를 탐색하고, 회차별 티켓 예매·결제·모바일 QR 입장·캘린더 일정 관리까지 한 번에 제공하는 Spring MVC 기반 웹 서비스입니다.

---

## 주요 기능

### 1. 일반 사용자 (User)
- **콘텐츠 탐색 및 맞춤 추천**: 메인(`/main`), 전시(`/exhibition`), 팝업(`/popup`), 상세 검색(`/search`) — 지역·카테고리·무료 여부·기간·인기순 필터 및 관심사 태그 기반 추천
- **회차별 예매 및 결제**: 날짜/시간대 선택(FullCalendar) → 권종별 수량 선택(최대 10매) → 무료 예매 즉시 확정 또는 **Toss Payments** 결제(카드·가상계좌) → 웹훅 입금 확인
- **취소·환불 정책**: 관람일 기준 D-day 구간별 자동 환불율 계산(D-8+: 100%, D-7: 90%, D-3: 70%, D-1: 50%) 및 가상계좌 환불 계좌 접수, 티켓 재고 자동 복구
- **마이페이지 & 캘린더**: 예약 내역/상세, 모바일 QR 티켓(`/ticket/{id}`), 찜 목록, 내 캘린더(예매 자동 등록 + 찜 일정 `PICK`), 방문 완료 리뷰 작성(별점·사진), 콘텐츠 Q&A 및 1:1 문의
- **소셜 로그인 & AI 챗봇**: Kakao / Naver OAuth 2.0 로그인, 로컬 Ollama(`gemma3`) 연동 AI 비서(`/ai/chat`)

### 2. 업체 회원 (Vendor)
- **콘텐츠 등록·수정**: 포스터 이미지·상세 설명(Naver SmartEditor2)·운영 기간 및 회차별 티켓 수량 일괄 생성
- **예약·입장 관리**: 업체별 예약 현황 조회, 현장 모바일 QR 스캔(`/common/mobile/{reserve_id}`)을 통한 이용 완료(`VISITED`) 처리
- **문의 응답**: 콘텐츠 Q&A 답변 및 관리자 대상 업체 1:1 문의(`/replyVendor/index`)

### 3. 관리자 (Admin)
- **콘텐츠 승인/운영 관리**: 업체 등록 요청 승인/반려(`/admin/content_request`), 게시 활성화·삭제 관리(`/admin/content_manage`)
- **회원 및 문의 관리**: 일반/업체 회원 조회(`/admin/user_manage`), 고객·업체 1:1 문의 답변

---

## 기술 스택

| 분류 | 기술 |
| :--- | :--- |
| **Backend** | Java 11, Spring Framework 5.2.25 (`spring-webmvc`, `spring-jdbc`, `spring-tx`), MyBatis 3.5.19, Lombok 1.18.42 |
| **Database** | MariaDB (`mariadb-java-client` 3.5.7), HikariCP 7.0.2, `log4jdbc-log4j2` |
| **Frontend** | JSP / JSTL 1.2, Vanilla CSS, jQuery 3.7.1, FullCalendar, Naver SmartEditor2 |
| **외부 연동** | Toss Payments API / JS SDK v1 / Webhook, Kakao OAuth 2.0, Naver OAuth 2.0, Ollama LLM, QR Code API |
| **Test / Build** | Maven (WAR), JUnit 5, Spring Test |
| **Infra / CI-CD** | Docker (`tomcat:9.0-jdk11`, `ROOT.war`), GitHub Actions (`.github/workflows/deploy.yml`), AWS EC2 |

---

## 프로젝트 구조

```text
goToDay/
├── .github/workflows/deploy.yml     # Maven 빌드 → Docker Hub 푸시 → EC2 배포 파이프라인
├── Dockerfile                       # Tomcat 9 (JDK 11) 기반 ROOT.war 이미지
├── pom.xml                          # Maven 의존성 및 플러그인 설정
└── src/
    ├── main/
    │   ├── java/
    │   │   ├── config/MvcConfig.java            # Spring MVC, HikariCP, MyBatis, 인터셉터 설정
    │   │   ├── util/                            # Login/Admin/VendorInterceptor, PageInfo 등
    │   │   └── kr/co/gotoday/
    │   │       ├── admin/                       # 관리자 콘텐츠 승인/회원 관리
    │   │       ├── calendar/                    # 마이페이지 캘린더 일정
    │   │       ├── cancel/                      # 결제 취소·가상계좌 환불·재고 복구
    │   │       ├── chatbot/                     # Ollama 연동 AI 비서
    │   │       ├── content/                     # 메인·전시·팝업·검색·상세·일정 API
    │   │       ├── contentLike/                 # 찜(하트) 토글
    │   │       ├── contentReply/                # 콘텐츠별 Q&A
    │   │       ├── mypage/                      # 마이페이지 통합 컨트롤러/서비스
    │   │       ├── payment/                     # 결제 VO/DTO/Mapper
    │   │       ├── reply/                       # 일반 고객 1:1 문의
    │   │       ├── replyVendor/                 # 업체 1:1 문의
    │   │       ├── reservation/                 # 예매·토스 승인·웹훅·모바일 티켓
    │   │       ├── review/                      # 방문 후기 및 별점 집계
    │   │       ├── user/                        # 로그인·회원가입·Kakao/Naver OAuth
    │   │       └── vendor/                      # 업체 콘텐츠·예약·QR 입장 관리
    │   ├── resources/
    │   │   ├── kr/co/gotoday/**Mapper.xml       # MyBatis SQL 매퍼 (14개)
    │   │   ├── db.properties.example            # DB 접속 설정 템플릿
    │   │   ├── api.properties.example           # Toss/Kakao/Naver/Ollama 키 템플릿
    │   │   └── application.properties.example   # 업로드 경로 템플릿
    │   └── webapp/
    │       ├── css/                             # 페이지별 스타일시트
    │       ├── img/                             # 정적 로고/아이콘
    │       ├── smarteditor/                     # Naver SmartEditor2
    │       └── WEB-INF/
    │           ├── web.xml                      # Servlet 3.1 + UTF-8 필터 + DispatcherServlet
    │           └── views/                       # JSP 뷰 (main, content, reserve_pay, mypage, vendor, admin 등)
    └── test/
        └── java/                                # JUnit 5 + Mockito 단위 테스트
```

---

## DB 테이블 개요 (14개 테이블, MyBatis 매퍼 기준)

| 테이블 | 설명 |
| :--- | :--- |
| `user`, `admin` | 일반(`role=0`)/업체(`role=1`)/소셜 회원 및 관리자 계정 |
| `tag`, `user_tag` | 관심사·지역·행사 유형 태그 및 사용자별 선택 태그 |
| `content`, `content_schedule` | 전시/팝업 정보 및 일자·회차별 잔여 티켓 재고 |
| `reservation`, `payment` | 예매 내역(`PENDING`/`DONE`/`VISITED`/`CANCELED`) 및 토스 결제·환불 정보 |
| `calendar`, `content_like` | 사용자 캘린더 일정(`reserve`/`PICK`) 및 찜 내역 |
| `review` | 방문 완료 예약 기준 별점·텍스트·사진 리뷰 |
| `content_reply`, `reply`, `reply_vendor` | 콘텐츠 Q&A, 고객 1:1 문의, 업체 1:1 문의 |

---

## 로컬 실행 및 설정 방법

### 1. 환경 설정 파일 생성
보안상 실제 접속 정보와 API 키는 `.gitignore`에 의해 제외되어 있습니다. 아래 템플릿을 복사해 값을 채워주세요.

```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
cp src/main/resources/api.properties.example src/main/resources/api.properties
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

- `db.properties`: MariaDB URL, 계정, 비밀번호, HikariCP 풀 크기
- `api.properties`: Toss Payments Secret Key, Kakao/Naver OAuth 키 및 Redirect URI, Ollama URL(선택)
- `application.properties`: 이미지 업로드 루트 경로(`upload.path`, 예: `C:/upload/` 또는 `/app/upload/`)
- SmartEditor 이미지 업로드는 환경변수 `UPLOAD_PATH`를 우선 참조하며, 미설정 시 웹앱 내부 `/upload` 경로로 폴백합니다.

### 2. 빌드 및 단위 테스트

```bash
# 단위 테스트 실행
mvn test

# WAR 패키징 (target/gotoday.war 생성)
mvn clean package
```

### 3. 실행 (Tomcat 9 또는 Docker)
- **로컬 Tomcat 9 (JDK 11)**: `target/gotoday.war`를 `webapps/ROOT.war`로 배포 후 실행 (`http://localhost:8080`)
- **Docker**:
  ```bash
  docker build -t gotoday:local .
  docker run -d --name gotoday -p 8080:8080 \
    -e UPLOAD_PATH=/app/upload \
    -v /local/upload:/app/upload \
    gotoday:local
  ```

---

## 코드 정리 및 개선 내역 (`chore/project-cleanup`)

포크 저장소 정리 작업에서 아래 항목을 개선했습니다.

1. **보안 및 인증 강화**
   - `LoginInterceptor`의 `POST` 무조건 통과 버그 제거 및 `AdminInterceptor`/`VendorInterceptor` fail-closed 전환
   - `@` 문자 유무 기반 관리자 판별을 명시적 `UserVO.admin == 1` 플래그로 교체, 회원가입 이메일 형식 검증 추가
   - 미사용 `/download.do` 임의 파일 읽기 취약점 제거, `Reply`/`ReplyVendor` 검색 SQL Injection(`#{}`, `<choose>` 화이트리스트) 차단
   - 문의 삭제 엔드포인트 `POST` 전환 및 소유권/권한 검증, 비밀 Q&A·티켓·업체 콘텐츠 수정 IDOR 차단, Kakao OAuth `state` 검증 및 Open Redirect 방지
   - SmartEditor 및 업체 포스터 업로드 이미지 확장자 화이트리스트·XSS 이스케이프 적용
2. **결제·예매·도메인 버그 수정**
   - 음수 티켓 수량 악용 및 클라이언트 스케줄 조작 방지(서버 DB 재조회 + 1~10매 검증)
   - 결제 취소/환불 소유권·중복 취소 차단, 재고 복구 상한(`LEAST`), 무료 예약 취소 판별 수정, Toss API 타임아웃·JSON 직렬화·웹훅 재검증 추가
   - MyBatis `resultType` 누락 5건(런타임 크래시), 인기순 쿼리 상태값(`DONE`/`VISITED`), KST 타임존, 마이페이지 페이지네이션, `CountQA` 무한 재귀, 리뷰 무검증 등록 수정
3. **불필요 자산·UI 정리 및 테스트**
   - 117.5 MB 중복 업로드 이미지(`src/main/resources/images/upload/`) 및 미사용 파일 27개(정적 HTML 프로토타입, 죽은 Java/JSP/Spring XML) 제거
   - `search.css` 디버그 `background: pink !important` 제거, `Pretendard` 웹폰트 로드, 버튼 색상 대비 개선(`#0077b6`), `:focus-visible`/`prefers-reduced-motion` 추가, 브랜드명 통일(`GoToday`), 주요 XSS 및 JS 오류 수정
   - 실행 불가 상태였던 DB 의존 테스트를 독립 실행 가능한 JUnit 5 단위 테스트로 교체
