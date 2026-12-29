# CLAUDE.md

## 명령어
Docker가 켜져 있어야 한다. DB 테스트와 로컬 실행 모두 Testcontainers로 Oracle을 띄운다(H2 없음).
- 전체 테스트(CI와 동일): `./gradlew test` (캐시 무시하고 다시 돌릴 때 `./gradlew cleanTest test`)
- 클래스 하나: `./gradlew test --tests '*클래스이름'`
- 로컬 실행: `src/test/java/com/ht/mini_bank/TestMiniBankApplication`
- Java 21, Spring Boot 4.0.x (Jackson 3: `tools.jackson.*`, `@WebMvcTest`는 `org.springframework.boot.webmvc.test.autoconfigure`)

## 구조
- 기능별 패키지(`com.ht.mini_bank.<기능>`), 안에서 `controller → service → mapper`
- 서비스는 클래스에 `@Transactional(readOnly = true)`, 쓰기 메서드에만 `@Transactional`
- MyBatis: 매퍼는 인터페이스, SQL은 `src/main/resources/mapper/*.xml` (어노테이션 SQL 안 씀). ID는 Oracle 시퀀스 + `<selectKey order="BEFORE">`
- 스키마는 Flyway(`db/migration`)가 관리한다. 적용된 `V*` 파일은 절대 고치지 않고 새 버전을 추가한다.
- 데이터 불변식(잔액 ≥ 0, 상태값, 거래 부호 등)은 가능하면 DB 제약으로 둔다.
- 새 클래스에는 역할을 설명하는 한국어 주석을 한두 문장 단다(무엇을 하는지, 어떤 클래스와 이어지는지). 코드만 봐도 아는 내용은 쓰지 않는다.

## 에러
- 서비스는 `BusinessException(ErrorCode)`를 던진다. 기능마다 `ErrorCode` enum을 둔다(HTTP 상태 + 메시지).
- 응답은 `GlobalExceptionAdvice`가 `ErrorResponse`(`errorCode` = enum 이름)로 바꾼다.
- 대상 없음 404, 업무 규칙 위반(잔액 부족, 비활성 계좌 등) 409

## 동시성
- 잔액을 바꾸는 작업은 계좌 행을 `SELECT ... FOR UPDATE`로 잠근 뒤 검사하고 갱신한다.
- 여러 계좌를 잠글 때는 데드락을 막기 위해 계좌번호 오름차순으로 잠근다.
- 같은 작업이 두 번 실행돼도 결과가 한 번과 같아야 하는 곳(배치, 지급)은 DB 유니크 키로 막는다.

## 테스트
- 테스트 이름은 동작을 설명하는 한국어 문장
- `*ServiceTest`: 순수 Mockito / `*ControllerTest`: `@WebMvcTest` + `@MockitoBean`, 상태 코드와 `$.errorCode` 둘 다 검사
- `*MapperTest`: `@MybatisTest` + Testcontainers, 테스트마다 롤백. 제약 위반 테스트는 메시지에 제약 이름이 있는지 검사
- 동시성·통합 테스트는 `@SpringBootTest` (실제 커밋)
- 기댓값은 계산식이 아니라 손으로 계산한 숫자로 쓴다.

## 작업 방식
- 브랜치·커밋·PR 규칙은 @CONTRIBUTING.md 를 따른다.
- 기능 규칙은 docs/ 를 따른다. 목록은 docs/README.md

## Claude 규칙
- 승인된 테스트를 통과시키려고 테스트를 고치지 않는다. 테스트가 틀렸다고 보면 이유를 보고한다.
- 이슈 범위 밖의 변경은 하지 않고 제안만 한다.
- docs/ 에 없는 규칙은 추측하지 말고 묻는다.
- docs/ 에 문서를 추가하거나 패키지를 바꾸면 docs/README.md 표도 함께 고친다.