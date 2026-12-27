import { useState } from 'react';
import { useSelector } from 'react-redux';
import { lotsOf } from '../../components/fields';
import { formatQty } from '../../components/pack';
import Table from '../../components/Table';
import SimulateDialog from '../production/SimulateDialog';
import { reservedQty } from '../shipment/reserved';

const KINDS = [['ALL', '전체'], ['MATERIAL', '자재'], ['SEMI', '반제품'], ['FINISHED', '완제품']];

export default function StockPage() {
  const { dashboard, wip, shipments } = useSelector((s) => s.data);
  const [kind, setKind] = useState('ALL');
  const [keyword, setKeyword] = useState('');
  const [open, setOpen] = useState(false);

  const rows = dashboard.items
    .filter((i) => (kind === 'ALL' || i.kind === kind) && i.name.toLowerCase().includes(keyword.toLowerCase()))
    .map((item) => {
      const reserved = reservedQty(shipments, item.code);
      const onFloor = wip.filter((w) => w.itemCode === item.code).map((w) => w.qtyLabel).join(', ');
      const dated = lotsOf(item, dashboard.lots).filter((l) => l.expiryDate);
      return { key: item.code, cells: [item.name, item.kindLabel, <b className={item.stockQty < 0 ? 'bad' : ''}>{formatQty(item, item.stockQty)}</b>,
        reserved ? formatQty(item, reserved) : '-', onFloor || '-',
        dated.length ? dated.map((l) => <div key={l.expiryDate}>{l.expiryDate} : {formatQty(item, l.qty)}</div>) : '-'] };
    });

  return (
    <>
      <div className="row">
        {KINDS.map(([k, label]) => (
          <button key={k} className={k === kind ? 'on' : ''} onClick={() => setKind(k)}>{label}</button>
        ))}
        <input placeholder="품명 검색" aria-label="품명 검색" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
        <button className="go" onClick={() => setOpen(true)}>생산 가능 수량</button>
        <a className="button" href="/api/stock/excel">재고 엑셀 받기</a>
      </div>
      <Table head={['품명', '구분', '재고', '출고 예약', '생산구역', '유통기한별']} rows={rows} empty="품목이 없습니다" />
      {open && <SimulateDialog onClose={() => setOpen(false)} />}
    </>
  );
}
