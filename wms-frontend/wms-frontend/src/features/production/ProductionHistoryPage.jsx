import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { dateTime } from '../../components/fields';
import Table from '../../components/Table';

export default function ProductionHistoryPage() {
  const productions = useSelector((s) => s.data.productions);
  const { run, busy } = useAction();
  return (
    <Table head={['일시', '품목', '수량', '유통기한', '메모', '상태', '']}
      rows={productions.map((p) => ({ key: p.id, cells: [dateTime(p.createdAt), p.itemName,
        p.reusedQty > 0 ? `${p.qtyLabel} (생산구역 재사용 ${p.reusedQty} 포함)` : p.qtyLabel,
        p.expiryDate ?? '-', p.note, p.status === 'DONE' ? '완료' : '취소',
        p.status === 'DONE' && <button disabled={busy} onClick={() => run(() => api.post(`/productions/${p.id}/cancel`))}>취소</button>] }))} />
  );
}
