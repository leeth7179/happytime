package com.example.wms.global.init;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * schema.sql 이 만든 테이블에 이후 변경분을 적용한다.
 * 몇 번을 실행해도 안전하고, 기존 데이터는 지우지 않는다. 시드 데이터보다 먼저 실행.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class SchemaMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    @Override
    public void run(ApplicationArguments args) {
        // 수량 소수 4자리 (예: 필름 1롤 / 5000EA = 0.0002)
        widen("item", "safety_stock", "NOT NULL DEFAULT 0");
        widen("item", "stock_qty", "NOT NULL DEFAULT 0");
        widen("stock_lot", "qty", "NOT NULL");
        widen("wip_lot", "qty", "NOT NULL");
        widen("stock_history", "delta", "NOT NULL");
        widen("stock_history", "balance", "NOT NULL");
        widen("bom_line", "qty", "NOT NULL");
        widen("production", "qty", "NOT NULL");
        widen("production", "reused_qty", "NOT NULL");
        widen("production_material", "qty", "NOT NULL");
        widen("shipment", "qty", "NULL");
        widen("shipment_lot", "qty", "NOT NULL");

        // 자재가 부족해도 사유를 적고 생산하면 재고가 음수가 된다
        dropConstraint("item", "ck_item_stock");
        addColumn("production", "note", "VARCHAR(500) NOT NULL DEFAULT ''");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tank (
                  slot     INT PRIMARY KEY,
                  item_id  BIGINT        NULL,
                  capacity DECIMAL(19,4) NOT NULL,
                  FOREIGN KEY (item_id) REFERENCES item(id)
                )""");

        // BOM 기준 수량/단위: qty 개를 상위 품목 base_qty [base_unit] 마다 사용
        addColumn("bom_line", "base_qty", "DECIMAL(19,4) NOT NULL DEFAULT 1");
        addColumn("bom_line", "base_unit", "VARCHAR(10) NOT NULL DEFAULT 'EA'");

        // 출고: 출고장 1건에 여러 품목, 예약 → 확정
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS shipment_line (
                  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                  shipment_id BIGINT        NOT NULL,
                  item_id     BIGINT        NOT NULL,
                  qty         DECIMAL(19,4) NOT NULL,
                  pick_date   DATE          NULL,
                  FOREIGN KEY (shipment_id) REFERENCES shipment(id),
                  FOREIGN KEY (item_id) REFERENCES item(id)
                )""");
        addColumn("shipment", "confirmed_at", "DATETIME(6) NULL");
        addColumn("shipment_lot", "line_id", "BIGINT NULL");
        // 품목/수량은 shipment_line 으로 옮겨서 더 이상 채우지 않는다
        makeNullable("shipment", "item_id", "BIGINT");
        makeNullable("shipment_lot", "shipment_id", "BIGINT");

        // 이전 출고 내역 옮기기
        jdbc.update("""
                INSERT INTO shipment_line (shipment_id, item_id, qty)
                SELECT s.id, s.item_id, s.qty FROM shipment s
                 WHERE s.item_id IS NOT NULL
                   AND NOT EXISTS (SELECT 1 FROM shipment_line l WHERE l.shipment_id = s.id)""");
        jdbc.update("""
                UPDATE shipment_lot SET line_id =
                  (SELECT MIN(l.id) FROM shipment_line l WHERE l.shipment_id = shipment_lot.shipment_id)
                 WHERE line_id IS NULL""");
        jdbc.update("UPDATE shipment SET confirmed_at = created_at WHERE confirmed_at IS NULL AND status <> 'RESERVED'");
    }

    private String info(String field, String table, String column) {
        var values = jdbc.queryForList("SELECT CAST(" + field + " AS CHAR) FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", String.class, table, column);
        return values.isEmpty() ? null : values.get(0);
    }

    private void widen(String table, String column, String rule) {
        if (!"4".equals(info("numeric_scale", table, column))) {
            jdbc.execute("ALTER TABLE " + table + " MODIFY " + column + " DECIMAL(19,4) " + rule);
        }
    }

    private void addColumn(String table, String column, String definition) {
        if (info("data_type", table, column) == null) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void dropConstraint(String table, String name) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.table_constraints "
                + "WHERE table_schema = DATABASE() AND table_name = ? AND constraint_name = ?", Integer.class, table, name);
        if (count != null && count > 0) jdbc.execute("ALTER TABLE " + table + " DROP CONSTRAINT " + name);
    }

    private void makeNullable(String table, String column, String type) {
        if ("NO".equals(info("is_nullable", table, column))) {
            jdbc.execute("ALTER TABLE " + table + " MODIFY " + column + " " + type + " NULL");
        }
    }
}
