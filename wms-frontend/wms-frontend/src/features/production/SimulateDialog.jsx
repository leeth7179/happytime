import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { PackInputs } from '../../components/fields';
import { match } from '../../components/hangul';
import Modal from '../../components/Modal';
import { EMPTY_QTY, toPackQty } from '../../components/pack';
import Table from '../../components/Table';

/** 품명을 고르면 최대 생산 수량, 원하는 수량을 넣으면 단계별 부족 자재 */
export default function SimulateDialog({ onClose }) {
  const { capacity, dashboard } = useSelector((s) => s.data);
  const [name, setName] = useState('');
  const [qty, setQty] = useState(EMPTY_QTY);
  const [result, setResult] = useState({ rows: [], error: '' });
  const found = capacity.find((c) => c.itemName === name.trim());
  const item = dashboard.items.find((i) => i.code === found?.itemCode);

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
    <Modal title="생산 가능 수량" onClose={onClose}>
      <input className="wide" autoComplete="off" placeholder="품명 또는 초성 입력 (예: ㅍ)" aria-label="품명" value={name}
        onChange={(e) => { setName(e.target.value); setQty(EMPTY_QTY); }} />
      {!found && (
        <div className="grid">
          {capacity.filter((c) => match(c.itemName, name)).map((c) => (
            <button key={c.itemCode} onClick={() => { setName(c.itemName); setQty(EMPTY_QTY); }}><b>{c.itemName}</b></button>
          ))}
        </div>
      )}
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
    </Modal>
  );
}
