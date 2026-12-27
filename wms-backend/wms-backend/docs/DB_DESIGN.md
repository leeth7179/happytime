# DB 설계

```mermaid
erDiagram
  item ||--o{ stock_lot : "창고 재고"
  item ||--o{ wip_lot : "생산구역 재고"
  item ||--o{ stock_history : "수불 이력"
  item ||--o{ bom : "상위 품목"
  bom ||--|{ bom_line : "구성"
  item ||--o{ bom_line : "하위 품목"
  item ||--o{ production : "생산"
  bom ||--o{ production : "적용 버전"
  production ||--o{ production_material : "투입 자재"
  shipment ||--|{ shipment_line : "출고 품목"
  item ||--o{ shipment_line : "출고"
  shipment_line ||--o{ shipment_lot : "차감 유통기한"
```

| 테이블 | 역할 | 주요 컬럼 |
|---|---|---|
| item | 품목 마스터 | code(UK), kind, safety_stock, stock_qty, case/box/pallet_qty, deleted, note |
| stock_lot | 유통기한별 창고 재고 | (item_id, expiry_date) UK, qty |
| wip_lot | 생산구역 재고 | (item_id, expiry_date) UK, qty |
| stock_history | 수불 이력 (추가만 함) | type, delta, balance, zone, memo |
| bom / bom_line | 버전 관리 BOM | (parent_id, version) UK, active |
| production / production_material | 생산과 투입 자재 | qty, reused_qty, status |
| shipment / shipment_line / shipment_lot | 출고장(예약→확정), 품목 줄, 차감 유통기한 | status, pick_date, qty |
| bom_line 기준 | 상위 base_qty [base_unit] 당 qty 소요 | EA, CASE, BOX, PALLET |

## 설계 규칙
- `item.stock_qty` = `stock_lot.qty` 합계. 생산구역(wip) 수량은 포함하지 않음.
- 재고 변경은 `StockMover` 한 곳에서만 하며, 품목 행을 잠근 뒤 처리.
- 유통기한 없음은 `9999-12-31`로 저장하고 API에서는 `null`.
- 품목은 논리 삭제, 취소는 행 삭제 없이 status 변경 + 반대 이력 추가.
- 수량은 `DECIMAL(19,4)`. `schema.sql` 이후 변경분은 `global/init/SchemaMigration`이 적용.
- `tank`: 식품 저장탱크 1~5번 (slot, item_id, capacity).
- 부족 생산을 허용하므로 `item.stock_qty`와 '유통기한 없음' lot 은 음수가 될 수 있고, 새 재고가 들어오면 자동으로 메운다. `production.note`에 사유를 남긴다.
