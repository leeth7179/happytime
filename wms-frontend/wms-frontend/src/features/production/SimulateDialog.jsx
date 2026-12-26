import { useEffect, useRef, useState } from 'react';
import { useSelector } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { PackInputs } from '../../components/fields';
import { EMPTY_QTY, toPackQty } from '../../components/pack';
import Table from '../../components/Table';

/** 품명을 고르면 최대 생산 수량, 원하는 수량을 넣으면 단계별 부족 자재 */
export default function SimulateDialog({ onClose }) {
  const { capacity, dashboard } = useSelector((s) => s.data);
  const ref = useRef(null);
  const [name, setName] = useState('');
  const [qty, setQty] = useState(EMPTY_QTY);
  const [result, setResult] = useState({ rows: [], error: '' });
  const found = capacity.find((c) => c.itemName === name.trim());
  const item = dashboard.items.find((i) => i.code === found?.itemCode);

  useEffect(() => { if (!ref.current.open) ref.current.showModal?.(); }, []);

  useEffect(() => {
    setResult({ rows: [], error: '' });
    if (!item || !Object.values(qty).some((v) => Number(v) > 0)) return undefined;
    let stale = false;
    api.post('/productions/simulate', { itemCode: item.code, qty: toPackQty(qty) })
      .then((r) => !stale && setResult({ rows: r.data, error: '' }))
      .catch((e) => !stale && setResult({ rows: [], error: errorMessage(e) }));
    return () => { stale = true; };
  }, [item?.code, qty]);

  return (
    <dialog ref={ref} onClose={onClose}>
      <h2>생산 가능 수량</h2>
      <input list="producible" placeholder="품명 입력" aria-label="품명" value={name}
        onChange={(e) => { setName(e.target.value); setQty(EMPTY_QTY); }} />
      <datalist id="producible">{capacity.map((c) => <option key={c.itemCode} value={c.itemName} />)}</datalist>
      {found
        ? <p>최대 <b>{found.nowLabel}</b> (반제품까지 만들면 {found.totalLabel})</p>
        : <p>BOM이 등록된 품명을 선택하세요</p>}
      {item && (
        <>
          <p>생산하고 싶은 수량</p>
          <div className="row"><PackInputs item={item} value={qty} onChange={setQty} /></div>
        </>
      )}
      {result.error && <p className="bad">{result.error}</p>}
      {result.rows.length > 0 && (
        <Table head={['자재', '필요', '현재', '결과']}
          rows={result.rows.map((r, i) => ({ key: i, cells: ['└ '.repeat(r.depth) + r.itemName, r.required, r.have,
            r.shortage > 0 ? <span className="bad">{r.shortage}{r.unit} 부족</span> : '충분'] }))} />
      )}
      <div className="row"><button onClick={onClose}>닫기</button></div>
    </dialog>
  );
}
