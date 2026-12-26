import { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { refreshAll } from './app/dataSlice';
import { setTab } from './app/uiSlice';
import { ZONES } from './features/auth/authSlice';
import ZoneSelector from './features/auth/ZoneSelector';
import BomPage from './features/bom/BomPage';
import Dashboard from './features/dashboard/Dashboard';
import ItemsPage from './features/items/ItemsPage';
import ProductionPage from './features/production/ProductionPage';
import ShipmentPage from './features/shipment/ShipmentPage';
import AdjustPage from './features/stock/AdjustPage';
import HistoryPage from './features/stock/HistoryPage';
import InboundPage from './features/stock/InboundPage';
import SendPage from './features/wip/SendPage';

const PAGES = {
  '대시보드': Dashboard, '실사 조정': AdjustPage, '품목': ItemsPage, '입고': InboundPage,
  BOM: BomPage, '생산': ProductionPage, '출고': ShipmentPage, '생산구역 반출': SendPage, '수불 이력': HistoryPage,
};

export default function App() {
  const dispatch = useDispatch();
  const zone = useSelector((s) => s.auth.zone);
  const { tab, message, bad } = useSelector((s) => s.ui);
  const Page = PAGES[tab];

  // 다른 PC에서 바꾼 내용도 보이도록 탭을 옮길 때마다 새로 읽는다
  useEffect(() => { dispatch(refreshAll()); }, [dispatch, zone, tab]);

  return (
    <>
      <header>
        <h1>창고 자재·완제품 관리</h1>
        <ZoneSelector />
      </header>
      <nav>
        {ZONES[zone].tabs.map((t) => (
          <button key={t} className={t === tab ? 'on' : ''} onClick={() => dispatch(setTab(t))}>{t}</button>
        ))}
      </nav>
      <div className={bad ? 'message bad' : 'message'} role="status">{message}</div>
      <main><Page /></main>
    </>
  );
}
