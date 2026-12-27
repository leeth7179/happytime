import { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { refreshAll } from './app/dataSlice';
import { setTab } from './app/uiSlice';
import { leave, ZONES } from './features/auth/authSlice';
import UserSelect, { Face } from './features/auth/UserSelect';
import ProductionHistoryPage from './features/production/ProductionHistoryPage';
import BomPage from './features/bom/BomPage';
import Dashboard from './features/dashboard/Dashboard';
import ItemsPage from './features/items/ItemsPage';
import ProductionPage from './features/production/ProductionPage';
import ShipmentPage from './features/shipment/ShipmentPage';
import AdjustPage from './features/stock/AdjustPage';
import HistoryPage from './features/stock/HistoryPage';
import StockPage from './features/stock/StockPage';
import InboundPage from './features/stock/InboundPage';
import SendPage from './features/wip/SendPage';

const GROUPS = {
  '대시보드': ['대시보드'],
  '재고': ['재고 조회', '실사 조정'],
  '입출고': ['입고', '생산구역 반출', '출고'],
  '생산': ['생산', 'BOM', '생산 내역'],
  '품목': ['품목'],
  '이력': ['수불 이력'],
};

const PAGES = {
  '생산 내역': ProductionHistoryPage,
  '재고 조회': StockPage,
  '대시보드': Dashboard, '실사 조정': AdjustPage, '품목': ItemsPage, '입고': InboundPage,
  BOM: BomPage, '생산': ProductionPage, '출고': ShipmentPage, '생산구역 반출': SendPage, '수불 이력': HistoryPage,
};

export default function App() {
  const dispatch = useDispatch();
  const zone = useSelector((s) => s.auth.zone);
  const { tab, message, bad } = useSelector((s) => s.ui);
  const Page = PAGES[tab];

  // 다른 PC에서 바꾼 내용도 보이도록 탭을 옮길 때마다 새로 읽는다
  useEffect(() => { if (zone) dispatch(refreshAll()); }, [dispatch, zone, tab]);

  if (!zone) return <UserSelect />;

  const allowed = ZONES[zone].tabs;
  const group = Object.keys(GROUPS).find((g) => GROUPS[g].includes(tab));
  const tabButton = (name, label, on) => (
    <button key={label} className={on ? 'on' : ''} onClick={() => dispatch(setTab(name))}>{label}</button>
  );

  return (
    <div className="layout">
      <aside>
        <h1>창고관리</h1>
        <nav>
          {Object.entries(GROUPS).map(([g, tabs]) => {
            const first = tabs.find((t) => allowed.includes(t));
            return first && tabButton(first, g, g === group);
          })}
        </nav>
      </aside>
      <header>
        <div className="sub">
          {GROUPS[group].filter((t) => allowed.includes(t)).map((t) => tabButton(t, t, t === tab))}
        </div>
        <button className="user" aria-label="사용자 전환" onClick={() => dispatch(leave())}>
          <Face zone={zone} />{ZONES[zone].label}
        </button>
      </header>
      <div className={bad ? 'message bad' : 'message'} role="status">{message}</div>
      <main><Page /></main>
    </div>
  );
}
