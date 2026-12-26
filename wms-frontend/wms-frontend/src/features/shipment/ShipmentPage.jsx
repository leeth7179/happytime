import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { dateTime, ItemSelect, LotSelect, PackInputs, useItemSelect } from '../../components/fields';
import { EMPTY_QTY, toPackQty } from '../../components/pack';
import Table from '../../components/Table';

export default function ShipmentPage() {
  const shipments = useSelector((s) => s.data.shipments);
  const select = useItemSelect((i) => i.kind === 'FINISHED');
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [lot, setLot] = useState('AUTO');
  const [destination, setDestination] = useState('');
  const [note, setNote] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(() => api.post('/shipments', { itemCode: select.item?.code, qty: toPackQty(qty), lot, destination, note }));
    if (ok) { setQty(EMPTY_QTY); setLot('AUTO'); setDestination(''); setNote(''); }
  };

  return (
    <>
      <h2>완제품 출고</h2>
      <form className="row" onSubmit={submit}>
        <ItemSelect {...select} setCode={(c) => { select.setCode(c); setQty(EMPTY_QTY); setLot('AUTO'); }} />
        <PackInputs item={select.item} value={qty} onChange={setQty} />
        <LotSelect item={select.item} value={lot} onChange={setLot} />
        <input placeholder="납품처" aria-label="납품처" value={destination} onChange={(e) => setDestination(e.target.value)} />
        <input placeholder="메모" aria-label="메모" value={note} onChange={(e) => setNote(e.target.value)} />
        <button className="go" disabled={busy || !select.item}>출고 처리</button>
      </form>
      <Table head={['일시', '품목', '수량', '유통기한', '납품처', '메모', '상태', '']}
        rows={shipments.map((s) => ({ key: s.id, cells: [dateTime(s.createdAt), s.itemName, s.qtyLabel,
          s.lots.map((l) => l.expiryDate ?? '없음').join(', '), s.destination, s.note, s.status === 'DONE' ? '완료' : '취소',
          s.status === 'DONE' && <button disabled={busy} onClick={() => run(() => api.post(`/shipments/${s.id}/cancel`))}>취소</button>] }))} />
    </>
  );
}
