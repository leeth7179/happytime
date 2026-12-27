# 창고 자재·완제품 관리 백엔드

## 실행
1. MariaDB 실행 후 `src/main/resources/application.yml`의 계정·비밀번호 수정
2. IntelliJ에서 `build.gradle` 열기 (JDK 17) 후 `WmsApplication` 실행
   - 터미널: Gradle 설치 후 `gradle wrapper && ./gradlew bootRun`
3. `http://localhost:8080/api/dashboard` 확인 (첫 실행 시 테이블과 테스트 데이터 생성)

MySQL을 쓰려면 `runtimeOnly 'com.mysql:mysql-connector-j'`로 바꾸고 URL을 `jdbc:mysql://...`로 변경.

## 패키지
```
com.example.wms
├── domain
│   ├── auth        구역 입장
│   ├── item        품목, 포장 단위, 엑셀 업로드
│   ├── stock       재고(lot), 입고, 폐기, 실사, 수불 이력, 엑셀 받기
│   ├── wip         생산구역 반출/복귀
│   ├── bom         BOM 버전, 다단계 구성
│   ├── production  생산 가능 수량, 생산 완료/취소
│   ├── shipment    출고/취소
│   └── dashboard   안전재고, 유통기한 현황
└── global          config, error, common, init
```

## API
재고를 바꾸는 요청은 헤더 `X-Zone: WAREHOUSE | PRODUCTION | ADMIN` 필요.

| 메서드 | 경로 | 설명 |
|---|---|---|
| POST | /api/auth/login | {zone, password} |
| GET | /api/dashboard | 대시보드 |
| GET, POST | /api/items | 조회, 등록 |
| PUT, DELETE | /api/items/{code} | 수정, 삭제 |
| PUT | /api/items/{code}/pack | 포장 단위 |
| POST | /api/items/excel | multipart `file` |
| POST | /api/stock/inbound, /waste, /adjust | 입고, 폐기, 실사 |
| GET | /api/stock/history?itemCode=&type=&from=&to=&page=&size= | 수불 이력 (엑셀도 같은 조건) |
| GET | /api/stock/history/options | 조회 조건 선택지 |
| GET | /api/stock/excel, /api/stock/history/excel | 엑셀 받기 |
| GET | /api/wip | 생산구역 재고 |
| POST | /api/wip/send, /api/wip/return | 반출, 복귀 |
| GET, POST | /api/boms | 조회, 새 버전 저장 |
| POST | /api/boms/{id}/activate, /deactivate | 사용, 중지 |
| GET | /api/boms/tree/{itemCode} | 다단계 구성 |
| GET, POST | /api/productions | 내역, 생산 완료 |
| GET / POST | /api/productions/capacity, /preview | 가능 수량, 필요 자재 |
| POST | /api/productions/{id}/cancel | 생산 취소 |
| GET, POST | /api/shipments | 내역, 출고 예약 |
| PUT, DELETE | /api/shipments/{id} | 예약 수정, 삭제 |
| POST | /api/shipments/{id}/confirm | 출고 확정 |
| POST | /api/shipments/{id}/cancel | 출고 취소 (관리자) |
| POST | /api/productions/simulate | 단계별 부족 자재 |
| GET, PUT | /api/tanks, /api/tanks/{slot} | 저장탱크 조회, 설정 (관리자) |
| POST | /api/test/reset | 테스트 데이터 초기화 |

## 요청 예시
```json
POST /api/stock/inbound
{"itemCode":"A001","qty":{"pallet":1,"box":2,"cases":null,"ea":5},"expiryDate":"2027-06-30","memo":"입고"}

POST /api/shipments
{"destination":"납품처","note":"","lines":[{"itemCode":"P001","qty":{"ea":1},"lot":"AUTO"}]}

POST /api/boms
{"parentCode":"S001","lines":[{"childCode":"M001","qty":4}]}
```
`lot`: `AUTO`(빠른 순), `NONE`(유통기한 없음), `yyyy-MM-dd`.
