import { useDispatch, useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import Table from '../../components/Table';
import { clear } from '../shipment/draftSlice';

export default function Dashboard() {
  const { items, lowStock, lots } = useSelector((s) => s.data.dashboard);
  const { run, busy } = useAction();
  const dispatch = useDispatch();
  const reset = async () => {
    if (!window.confirm('모든 데이터를 지우고 테스트 데이터로 되돌릴까요?')) return;
    if (await run(() => api.post('/test/reset'), '초기화했습니다')) dispatch(clear());
  };

  return (
    <>
      <h2>안전재고 미달 {lowStock.length}건</h2>
      <Table head={['품목', '현재', '안전재고', '부족']} empty="미달 품목이 없습니다"
        rows={lowStock.map((i) => ({ key: i.code, cells: [i.name, <span className="bad">{i.stockQty}</span>, i.safetyStock, +(i.safetyStock - i.stockQty).toFixed(3)] }))} />
      <h2>전체 재고</h2>
      <Table head={['코드', '품명', '구분', '재고', '단위', '포장 환산']}
        rows={items.map((i) => ({ key: i.code, cells: [i.code, i.name, i.kindLabel, i.stockQty, i.unit, i.boxQty != null ? i.stockLabel : ''] }))} />
      <h2>유통기한별 재고</h2>
      <Table head={['품목', '유통기한', '수량', '통합 재고', '상태']}
        rows={lots.map((l) => ({ key: `${l.itemCode}|${l.expiryDate}`, cells: [l.itemName, l.expiryDate ?? '없음', l.qtyLabel, l.totalLabel, <span className={l.status === '정상' ? '' : 'bad'}>{l.status}</span>] }))} />
      <div className="row">
        <a className="button" href="/api/stock/excel">재고 엑셀 받기</a>
        <button disabled={busy} onClick={reset}>테스트 데이터 초기화</button>
      </div>
    </>
  );
}
