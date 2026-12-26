# 창고 자재·완제품 관리 프론트엔드

Node.js 20 이상이 필요합니다. 백엔드(8080)를 먼저 켠 뒤 실행합니다.

```bash
npm install
npm run dev     # http://localhost:5173
```

## 구조
```
src
├── api          axios 설정
├── app          store, 공통 데이터 slice, useAction
├── components   표, 입력칸, 포장 단위 계산
└── features     auth, dashboard, items, stock, wip, bom, production, shipment
```

- `/api` 요청은 Vite 프록시가 `localhost:8080`으로 전달합니다.
- 구역별 탭은 `features/auth/authSlice.js`의 `ZONES`에서 바꿉니다.
