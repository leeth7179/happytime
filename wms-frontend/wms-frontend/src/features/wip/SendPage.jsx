import { useState } from 'react';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { ItemSelect, LotSelect, PackInputs, useItemSelect } from '../../components/fields';
import { EMPTY_QTY, toPackQty } from '../../components/pack';
import WipTable from './WipTable';

export default function SendPage() {
  const select = useItemSelect((i) => i.kind !== 'MATERIAL');
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [lot, setLot] = useState('AUTO');

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(() => api.post('/wip/send', { itemCode: select.item?.code, qty: toPackQty(qty), lot }));
    if (ok) { setQty(EMPTY_QTY); setLot('AUTO'); }
  };

  return (
    <>
      <h2>창고에서 생산구역으로 보내기</h2>
      <form className="row" onSubmit={submit}>
        <ItemSelect {...select} setCode={(c) => { select.setCode(c); setQty(EMPTY_QTY); setLot('AUTO'); }} />
        <PackInputs item={select.item} value={qty} onChange={setQty} />
        <LotSelect item={select.item} value={lot} onChange={setLot} />
        <button className="go" disabled={busy || !select.item}>생산구역으로 보내기</button>
      </form>
      <WipTable />
    </>
  );
}
