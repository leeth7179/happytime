import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { lotsOf } from '../../components/fields';
import { EMPTY_QTY, formatQty, toPackQty, units, UNIT_KEYS } from '../../components/pack';

const EMPTY_ROW = { ...EMPTY_QTY, memo: '', date: '' };

export default function AdjustPage() {
  const { items, lots } = useSelector((s) => s.data.dashboard);
  const { run, busy } = useAction();
  const [kind, setKind] = useState('MATERIAL');
  const [inputs, setInputs] = useState({}); // 행 key → 입력값
  const [added, setAdded] = useState([]); // 새 유통기한 줄

  const rows = items.filter((i) => i.kind === kind).flatMap((item) => {
    const existing = lotsOf(item, lots).map((l) => ({ key: `${item.code}|${l.expiryDate}`, item, ...l }));
    const extra = added.filter((a) => a.code === item.code).map((a) => ({ key: a.key, item, qty: 0, isNew: true }));
    // 재고가 없는 품목도 한 줄은 보여준다
    const base = existing.length ? existing : [{ key: `${item.code}|new`, item, qty: 0, isNew: true }];
    return [...base, ...extra];
  });

  const clear = () => { setInputs({}); setAdded([]); };
  const set = (key, name, value) => setInputs((prev) => ({ ...prev, [key]: { ...EMPTY_ROW, ...prev[key], [name]: value } }));

  const submit = async () => {
    const changed = rows
      .filter((r) => UNIT_KEYS.some((k) => inputs[r.key]?.[k]))
      .map((r) => {
        const v = inputs[r.key];
        return { itemCode: r.item.code, expiryDate: (r.isNew ? v.date : r.expiryDate) || null, qty: toPackQty(v), memo: v.memo };
      });
    if (await run(() => api.post('/stock/adjust', { rows: changed }))) clear();
  };

  return (
    <>
      <div className="row">
        {[['MATERIAL', '자재'], ['SEMI', '반제품'], ['FINISHED', '완제품']].map(([k, label]) => (
          <button key={k} className={k === kind ? 'on' : ''} onClick={() => { setKind(k); clear(); }}>{label}</button>
        ))}
      </div>
      <p>폐기할 것을 뺀 <b>실제 남은 수량</b>을 적고, 사유를 입력하세요. 빈 줄은 바뀌지 않습니다.</p>
      <div className="table">
        <table>
          <thead><tr>{['품명', '현재고', '실제 수량', '사유', '유통기한', ''].map((h) => <th key={h}>{h}</th>)}</tr></thead>
          <tbody>
            {rows.map((r) => {
              const v = inputs[r.key] ?? EMPTY_ROW;
              const input = (name, label, props) => (
                <input aria-label={`${r.item.name} ${label}`} value={v[name]} {...props}
                  onChange={(e) => set(r.key, name, e.target.value)} />
              );
              return (
                <tr key={r.key}>
                  <td>{r.item.name}</td>
                  <td>{formatQty(r.item, r.qty)}</td>
                  <td>{units(r.item).map((u) => <span key={u.key}>{input(u.key, u.label, { type: 'number', min: 0, step: 'any', placeholder: u.label, className: 'qty' })}</span>)}</td>
                  <td>{input('memo', '사유')}</td>
                  <td>{r.isNew ? input('date', '유통기한', { type: 'date' }) : r.expiryDate ?? '없음'}</td>
                  <td><button onClick={() => setAdded([...added, { code: r.item.code, key: `${r.item.code}|add${Date.now()}` }])}>+ 유통기한</button></td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      <div className="row"><button className="go" disabled={busy} onClick={submit}>조정하기</button></div>
    </>
  );
}
