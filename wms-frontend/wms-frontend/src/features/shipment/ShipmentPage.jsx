import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { api } from '../../api/client';
import { say } from '../../app/uiSlice';
import { useAction } from '../../app/useAction';
import { dateTime, ItemSelect, LotSelect, lotsOf, PackInputs, useItemSelect } from '../../components/fields';
import { EMPTY_QTY, formatQty, units } from '../../components/pack';
import Table from '../../components/Table';
import { addLine, clear, load, removeLine, setHeader } from './draftSlice';
import { reservedQty } from './reserved';

const today = () => new Date().toLocaleDateString('sv');
const usable = (lots) => Math.max(0, lots.filter((l) => !l.expiryDate || l.expiryDate >= today()).reduce((t, l) => t + l.qty, 0));
const lotLabel = (lot) => (lot === 'AUTO' ? '자동 (빠른 순)' : lot === 'NONE' ? '없음' : lot);

export default function ShipmentPage() {
  const dispatch = useDispatch();
  const { shipments, dashboard } = useSelector((s) => s.data);
  const draft = useSelector((s) => s.draft);
  const admin = useSelector((s) => s.auth.zone === 'ADMIN');
  const select = useItemSelect((i) => i.kind === 'FINISHED');
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [lot, setLot] = useState('AUTO');
  const [deleting, setDeleting] = useState(null);

  const itemOf = (code) => dashboard.items.find((i) => i.code === code);

  const add = (e) => {
    e.preventDefault();
    if (!select.item) return;
    // 포장 단위 → 개수 (units 순서와 무관하게 formatQty 와 같은 환산)
    const { boxQty, caseQty, palletQty } = select.item;
    const box = boxQty == null ? 0 : Math.max(caseQty, 1) * boxQty;
    const size = { pallet: box * (palletQty ?? 0), box, cases: caseQty ?? 0, ea: 1 };
    const counts = units(select.item).map((u) => [u.key, Number(qty[u.key])]);
    const total = counts.reduce((t, [k, n]) => t + n * size[k], 0);
    if (counts.some(([, n]) => n < 0 || !Number.isInteger(n)) || !total) {
      return dispatch(say({ message: '수량을 확인하세요', bad: true }));
    }
    dispatch(addLine({ itemCode: select.item.code, qty: total, lot }));
    dispatch(say({ message: '담았습니다' }));
    setQty(EMPTY_QTY);
  };

  /** 화면 표시용 확인. 최종 판정은 서버가 한다 */
  const lack = (line) => {
    const item = itemOf(line.itemCode);
    if (!item) return true;
    const lots = lotsOf(item, dashboard.lots);
    const inDraft = (only) => draft.lines
      .filter((l) => l.itemCode === line.itemCode && (only === undefined || l.lot === only))
      .reduce((t, l) => t + l.qty, 0);
    if (inDraft() > usable(lots) - reservedQty(shipments, line.itemCode, undefined, draft.editId)) return true;
    if (line.lot === 'AUTO') return false;
    const stock = lots.find((l) => (l.expiryDate ?? 'NONE') === line.lot)?.qty ?? 0;
    return inDraft(line.lot) > stock - reservedQty(shipments, line.itemCode, line.lot, draft.editId);
  };

  const save = async () => {
    const body = {
      destination: draft.destination,
      note: draft.note,
      lines: draft.lines.map((l) => ({ itemCode: l.itemCode, qty: { ea: l.qty }, lot: l.lot })),
    };
    const call = () => (draft.editId ? api.put(`/shipments/${draft.editId}`, body) : api.post('/shipments', body));
    if (await run(call, draft.editId ? '수정했습니다' : '예약했습니다')) dispatch(clear());
  };

  const remove = async (id) => {
    if (deleting !== id) return setDeleting(id);
    setDeleting(null);
    if (await run(() => api.delete(`/shipments/${id}`), '삭제했습니다')) {
      if (draft.editId === id) dispatch(clear());
    }
  };

  const linesOf = (s) => s.lines.map((l) => (
    <div key={`${l.itemCode}|${l.lot}`}>
      {l.itemName} {l.qtyLabel} {l.lot !== 'AUTO' && `(${lotLabel(l.lot)})`}
    </div>
  ));
  const header = (name, label) => (
    <input placeholder={label} aria-label={label} value={draft[name]}
      onChange={(e) => dispatch(setHeader({ [name]: e.target.value }))} />
  );
  const reservations = shipments.filter((s) => s.status === 'RESERVED');

  return (
    <>
      <h2>{draft.editId ? '예약 출고장 수정' : '① 출고장 작성'}</h2>
      <div className="row">{header('destination', '납품처')}{header('note', '메모')}</div>
      <form className="row" onSubmit={add}>
        <ItemSelect {...select} setCode={(c) => { select.setCode(c); setQty(EMPTY_QTY); setLot('AUTO'); }} />
        <PackInputs item={select.item} value={qty} onChange={setQty} />
        <LotSelect item={select.item} value={lot} onChange={setLot} />
        <button disabled={!select.item}>+ 품목 담기</button>
      </form>
      <Table head={['품목', '수량', '유통기한', '재고 확인', '']} empty="담은 품목이 없습니다"
        rows={draft.lines.map((l, i) => {
          const item = itemOf(l.itemCode);
          return { key: `${l.itemCode}|${l.lot}`, cells: [item?.name ?? l.itemCode, item ? formatQty(item, l.qty) : l.qty,
            lotLabel(l.lot), lack(l) ? <span className="bad">부족</span> : '충분',
            <button onClick={() => dispatch(removeLine(i))}>빼기</button>] };
        })} />
      <div className="row">
        <button className="go" disabled={busy || !draft.lines.length} onClick={save}>
          {draft.editId ? '② 수정 저장' : '② 출고 예약'}
        </button>
        {draft.editId && <button onClick={() => dispatch(clear())}>수정 취소</button>}
      </div>

      <h2>③ 출고 예약 {reservations.length}건</h2>
      <Table head={['예약일시', '납품처', '메모', '품목', '']}
        rows={reservations.map((s) => ({ key: s.id, cells: [dateTime(s.createdAt), s.destination, s.note, linesOf(s),
          <>
            <button className="go" disabled={busy || draft.editId === s.id}
              onClick={() => run(() => api.post(`/shipments/${s.id}/confirm`), '출고 확정했습니다')}>출고 확정</button>{' '}
            <button onClick={() => dispatch(load(s))}>수정</button>{' '}
            <button disabled={busy} onClick={() => remove(s.id)}>{deleting === s.id ? '삭제 확인' : '삭제'}</button>
          </>] }))} />

      <h2>출고 확정 내역</h2>
      <Table head={['확정일시', '납품처', '메모', '품목', '상태', '']}
        rows={shipments.filter((s) => s.status !== 'RESERVED').map((s) => ({ key: s.id, cells: [
          dateTime(s.confirmedAt ?? s.createdAt), s.destination, s.note, linesOf(s), s.status === 'DONE' ? '확정' : '취소',
          s.status === 'DONE' && (admin
            ? <button disabled={busy} onClick={() => run(() => api.post(`/shipments/${s.id}/cancel`), '취소했습니다')}>출고 취소</button>
            : '취소는 관리자만')] }))} />
    </>
  );
}
