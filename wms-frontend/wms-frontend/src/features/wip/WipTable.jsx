import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import Table from '../../components/Table';

export default function WipTable() {
  const wip = useSelector((s) => s.data.wip);
  const { run, busy } = useAction();
  return (
    <>
      <h2>생산구역에 올라가 있는 재고</h2>
      <Table head={['품목', '유통기한', '수량', '']}
        rows={wip.map((w) => ({ key: `${w.itemCode}|${w.expiryDate}`, cells: [w.itemName, w.expiryDate ?? '없음', w.qtyLabel,
          <button className="go" disabled={busy}
            onClick={() => run(() => api.post('/wip/return', { itemCode: w.itemCode, expiryDate: w.expiryDate }))}>창고로 복귀</button>] }))} />
    </>
  );
}
