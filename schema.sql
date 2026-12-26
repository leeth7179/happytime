-- expiry_date = '9999-12-31' 은 "유통기한 없음" (UNIQUE 보장 + 선입선출 정렬 시 맨 뒤)
CREATE TABLE IF NOT EXISTS item (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  code             VARCHAR(30)   NOT NULL UNIQUE,
  name             VARCHAR(100)  NOT NULL,
  kind             VARCHAR(20)   NOT NULL,
  unit             VARCHAR(10)   NOT NULL,
  safety_stock     DECIMAL(15,3) NOT NULL DEFAULT 0,
  stock_qty        DECIMAL(15,3) NOT NULL DEFAULT 0,
  case_qty         INT NULL,
  box_qty          INT NULL,
  pallet_qty       INT NULL,
  deleted          BOOLEAN       NOT NULL DEFAULT FALSE,
  note             VARCHAR(300)  NOT NULL DEFAULT '',
  CONSTRAINT ck_item_stock CHECK (stock_qty >= 0)
) DEFAULT CHARSET=utf8mb4;

-- 기존 DB에 note 컬럼 추가 (MariaDB, MySQL 공통. 여러 번 실행해도 안전)
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'item' AND column_name = 'note') = 0,
              'ALTER TABLE item ADD COLUMN note VARCHAR(300) NOT NULL DEFAULT ''''', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS stock_lot (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id     BIGINT        NOT NULL,
  expiry_date DATE          NOT NULL,
  qty         DECIMAL(15,3) NOT NULL,
  UNIQUE KEY uk_stock_lot (item_id, expiry_date),
  FOREIGN KEY (item_id) REFERENCES item(id)
);

CREATE TABLE IF NOT EXISTS wip_lot (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id     BIGINT        NOT NULL,
  expiry_date DATE          NOT NULL,
  qty         DECIMAL(15,3) NOT NULL,
  UNIQUE KEY uk_wip_lot (item_id, expiry_date),
  FOREIGN KEY (item_id) REFERENCES item(id)
);

CREATE TABLE IF NOT EXISTS stock_history (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  created_at  DATETIME(6)   NOT NULL,
  type        VARCHAR(30)   NOT NULL,
  item_id     BIGINT        NOT NULL,
  expiry_date DATE          NOT NULL,
  delta       DECIMAL(15,3) NOT NULL,
  balance     DECIMAL(15,3) NOT NULL,
  zone        VARCHAR(20)   NOT NULL,
  memo        VARCHAR(500)  NOT NULL DEFAULT '',
  KEY idx_history_item (item_id, id),
  FOREIGN KEY (item_id) REFERENCES item(id)
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bom (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  parent_id  BIGINT  NOT NULL,
  version    INT     NOT NULL,
  active     BOOLEAN NOT NULL,
  UNIQUE KEY uk_bom (parent_id, version),
  FOREIGN KEY (parent_id) REFERENCES item(id)
);

CREATE TABLE IF NOT EXISTS bom_line (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  bom_id   BIGINT        NOT NULL,
  child_id BIGINT        NOT NULL,
  qty      DECIMAL(15,3) NOT NULL,
  UNIQUE KEY uk_bom_line (bom_id, child_id),
  FOREIGN KEY (bom_id) REFERENCES bom(id),
  FOREIGN KEY (child_id) REFERENCES item(id)
);

CREATE TABLE IF NOT EXISTS production (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id     BIGINT        NOT NULL,
  bom_id      BIGINT        NOT NULL,
  qty         DECIMAL(15,3) NOT NULL,
  reused_qty  DECIMAL(15,3) NOT NULL,
  expiry_date DATE          NOT NULL,
  status      VARCHAR(10)   NOT NULL,
  created_at  DATETIME(6)   NOT NULL,
  canceled_at DATETIME(6)   NULL,
  FOREIGN KEY (item_id) REFERENCES item(id),
  FOREIGN KEY (bom_id) REFERENCES bom(id)
);

CREATE TABLE IF NOT EXISTS production_material (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  production_id BIGINT        NOT NULL,
  item_id       BIGINT        NOT NULL,
  expiry_date   DATE          NOT NULL,
  qty           DECIMAL(15,3) NOT NULL,
  FOREIGN KEY (production_id) REFERENCES production(id),
  FOREIGN KEY (item_id) REFERENCES item(id)
);

CREATE TABLE IF NOT EXISTS shipment (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id     BIGINT        NOT NULL,
  qty         DECIMAL(15,3) NOT NULL,
  destination VARCHAR(100)  NOT NULL DEFAULT '',
  note        VARCHAR(300)  NOT NULL DEFAULT '',
  status      VARCHAR(10)   NOT NULL,
  created_at  DATETIME(6)   NOT NULL,
  canceled_at DATETIME(6)   NULL,
  FOREIGN KEY (item_id) REFERENCES item(id)
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS shipment_lot (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  shipment_id BIGINT        NOT NULL,
  expiry_date DATE          NOT NULL,
  qty         DECIMAL(15,3) NOT NULL,
  FOREIGN KEY (shipment_id) REFERENCES shipment(id)
);
