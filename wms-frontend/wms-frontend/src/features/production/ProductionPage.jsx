import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { say } from '../../app/uiSlice';
import { useAction } from '../../app/useAction';
import { dateTime, ExpiryInput, ItemSelect, PackInputs, useItemSelect } from '../../components/fields';
import { EMPTY_QTY, formatQty, toPackQty } from '../../components/pack';
import Table from '../../components/Table';
import WipTable from '../wip/WipTable';

export default function ProductionPage() {
  const dispatch = useDispatch();
  const { boms, capacity, productions } = useSelector((s) => s.data);
  const select = useItemSelect((i) => boms.some((b) => b.active && b.parentCode === i.code));
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [expiry, setExpiry] = useState('');
  const [preview, setPreview] = useState(null);

  const body = () => ({ itemCode: select.item?.code, qty: toPackQty(qty), expiryDate: expiry || null });
  const reset = () => { setQty(EMPTY_QTY); setExpiry(''); setPreview(null); };

  const check = async () => {
    try {
      setPreview((await api.post('/productions/preview', body())).data);
      dispatch(say({ message: '' }));
    } catch (error) {
      setPreview(null);
      dispatch(say({ message: errorMessage(error), bad: true }));
    }
  };
  const complete = async (e) => {
    e.preventDefault();
    if (await run(() => api.post('/productions', body()))) reset();
  };

  return (
    <>
      <h2>생산 가능 수량</h2>
      <Table head={['품목', '지금 재고로', '반제품까지 만들면']}
        rows={capacity.map((c) => ({ key: c.itemCode, cells: [c.itemName, c.nowLabel, c.totalLabel] }))} />
      <h2>생산 완료 처리</h2>
      <form className="row" onSubmit={complete}>
        <ItemSelect {...select} setCode={(c) => { select.setCode(c); reset(); }} />
        <PackInputs item={select.item} value={qty} onChange={(v) => { setQty(v); setPreview(null); }} />
        <ExpiryInput value={expiry} onChange={(v) => { setExpiry(v); setPreview(null); }} />
        <button type="button" disabled={!select.item} onClick={check}>필요 자재 확인</button>
        <button className="go" disabled={busy || !select.item}>생산 완료</button>
      </form>
      {preview && select.item && (
        <>
          <p>완료 {formatQty(select.item, preview.qty)} 중 신규 생산 {formatQty(select.item, preview.newQty)} (같은 유통기한의 생산구역 재고는 제외)</p>
          <Table head={['자재', '필요', '사용 가능', '부족']}
            rows={preview.materials.map((m) => ({ key: m.itemCode, cells: [m.itemName, m.required, m.usable, <span className={m.shortage > 0 ? 'bad' : ''}>{m.shortage}</span>] }))} />
        </>
      )}
      <WipTable />
      <h2>생산 내역</h2>
      <Table head={['일시', '품목', '수량', '유통기한', '상태', '']}
        rows={productions.map((p) => ({ key: p.id, cells: [dateTime(p.createdAt), p.itemName,
          p.reusedQty > 0 ? `${p.qtyLabel} (생산구역 재사용 ${p.reusedQty} 포함)` : p.qtyLabel,
          p.expiryDate ?? '-', p.status === 'DONE' ? '완료' : '취소',
          p.status === 'DONE' && <button disabled={busy} onClick={() => run(() => api.post(`/productions/${p.id}/cancel`))}>취소</button>] }))} />
    </>
  );
}
