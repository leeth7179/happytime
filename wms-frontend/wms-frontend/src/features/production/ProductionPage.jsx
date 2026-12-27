import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { say } from '../../app/uiSlice';
import { match } from '../../components/hangul';
import { formatQty } from '../../components/pack';
import WipTable from '../wip/WipTable';
import ProduceDialog from './ProduceDialog';

export default function ProductionPage() {
  const dispatch = useDispatch();
  const { capacity, dashboard } = useSelector((s) => s.data);
  const [query, setQuery] = useState('');
  const [selected, setSelected] = useState(null);

  const products = capacity
    .map((c) => ({ ...c, item: dashboard.items.find((i) => i.code === c.itemCode) }))
    .filter((c) => c.item && match(c.itemName, query));
  const open = (item) => { dispatch(say({ message: '' })); setSelected(item.code); };
  const item = dashboard.items.find((i) => i.code === selected);

  return (
    <>
      <h2>생산할 제품을 선택하세요</h2>
      <input className="wide" autoComplete="off" placeholder="품명 또는 초성 검색 (예: ㅍ)" aria-label="품명 검색"
        value={query} onChange={(e) => setQuery(e.target.value)} />
      <div className="grid">
        {products.map((c) => (
          <button key={c.itemCode} onClick={() => open(c.item)}>
            <b>{c.itemName}</b>
            <small>{c.item.kindLabel}</small>
            <small>재고 {formatQty(c.item, c.item.stockQty)}</small>
            <small>생산 가능 {c.nowLabel}</small>
          </button>
        ))}
        {!products.length && <p>해당하는 제품이 없습니다</p>}
      </div>
      <WipTable />
      {item && <ProduceDialog item={item} onClose={() => setSelected(null)} />}
    </>
  );
}
