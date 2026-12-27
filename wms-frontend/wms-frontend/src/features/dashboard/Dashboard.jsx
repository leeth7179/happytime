import { useDispatch, useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { formatQty } from '../../components/pack';
import Table from '../../components/Table';
import { clear } from '../shipment/draftSlice';
import Tanks from './Tanks';

/** 오늘부터 유통기한까지 남은 일수 */
const daysLeft = (date) => Math.round((new Date(date) - new Date(new Date().toLocaleDateString('sv'))) / 864e5);

export default function Dashboard() {
  const dispatch = useDispatch();
  const { items, lowStock, lots } = useSelector((s) => s.data.dashboard);
  const admin = useSelector((s) => s.auth.zone === 'ADMIN');
  const { run, busy } = useAction();
  const itemOf = (code) => items.find((i) => i.code === code);

  const soon = lots
    .filter((l) => l.expiryDate && l.qty > 0 && daysLeft(l.expiryDate) <= 30)
    .map((l) => ({ ...l, days: daysLeft(l.expiryDate) }))
    .sort((a, b) => a.days - b.days);

  const reset = async () => {
    if (!window.confirm('모든 데이터를 지우고 테스트 데이터로 되돌릴까요?')) return;
    if (await run(() => api.post('/test/reset'), '초기화했습니다')) dispatch(clear());
  };

  return (
    <>
      <div className="two">
        <section>
          <h2>안전재고 미달 {lowStock.length}건</h2>
          <Table head={['품목', '현재', '안전재고', '부족']} empty="미달 품목이 없습니다"
            rows={lowStock.map((i) => ({ key: i.code, cells: [i.name, <span className="bad">{formatQty(i, i.stockQty)}</span>,
              formatQty(i, i.safetyStock), formatQty(i, +(i.safetyStock - i.stockQty).toFixed(4))] }))} />
        </section>
        <section>
          <h2>유통기한 임박 {soon.length}건</h2>
          <Table head={['품목', '유통기한', '수량', '남은 기간']} empty="임박한 재고가 없습니다"
            rows={soon.map((l) => ({ key: `${l.itemCode}|${l.expiryDate}`, cells: [l.itemName, l.expiryDate,
              itemOf(l.itemCode) ? formatQty(itemOf(l.itemCode), l.qty) : l.qty,
              <span className="bad">{l.days < 0 ? '만료' : `${l.days}일`}</span>] }))} />
        </section>
      </div>
      <Tanks />
      {admin && <div className="row"><button disabled={busy} onClick={reset}>테스트 데이터 초기화</button></div>}
    </>
  );
}
