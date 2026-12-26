import { useState } from 'react';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { ExpiryInput, ItemSelect, PackInputs, useItemSelect } from '../../components/fields';
import { EMPTY_QTY, toPackQty } from '../../components/pack';

export default function InboundPage() {
  const select = useItemSelect((i) => i.kind === 'MATERIAL');
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [expiry, setExpiry] = useState('');
  const [memo, setMemo] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(() => api.post('/stock/inbound', {
      itemCode: select.item?.code, qty: toPackQty(qty), expiryDate: expiry || null, memo,
    }));
    if (ok) { setQty(EMPTY_QTY); setExpiry(''); setMemo(''); }
  };

  return (
    <>
      <h2>자재 입고</h2>
      <form className="row" onSubmit={submit}>
        <ItemSelect {...select} setCode={(c) => { select.setCode(c); setQty(EMPTY_QTY); }} />
        <PackInputs item={select.item} value={qty} onChange={setQty} />
        <ExpiryInput value={expiry} onChange={setExpiry} />
        <input placeholder="메모" aria-label="메모" value={memo} onChange={(e) => setMemo(e.target.value)} />
        <button className="go" disabled={busy || !select.item}>입고 처리</button>
      </form>
    </>
  );
}
