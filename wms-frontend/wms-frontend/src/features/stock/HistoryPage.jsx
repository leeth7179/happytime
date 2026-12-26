import { useEffect, useState } from 'react';
import { useDispatch } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { say } from '../../app/uiSlice';
import { dateTime } from '../../components/fields';
import Table from '../../components/Table';

const today = () => new Date().toLocaleDateString('sv');

/** 화면의 조회 조건 → API 파라미터 */
function toParams({ mode, day, month, itemCode, type }) {
  const params = {};
  if (mode === 'day' && day) Object.assign(params, { from: day, to: day });
  if (mode === 'month' && month) {
    const [y, m] = month.split('-').map(Number);
    Object.assign(params, { from: `${month}-01`, to: `${month}-${new Date(y, m, 0).getDate()}` });
  }
  if (itemCode) params.itemCode = itemCode;
  if (type) params.type = type;
  return params;
}

export default function HistoryPage() {
  const dispatch = useDispatch();
  const [filter, setFilter] = useState({ mode: 'all', day: today(), month: today().slice(0, 7), itemCode: '', type: '' });
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalPages: 0, totalElements: 0 });
  const [options, setOptions] = useState({ items: [], types: [] });
  const query = new URLSearchParams(toParams(filter)).toString();

  const fail = (e) => dispatch(say({ message: errorMessage(e), bad: true }));

  useEffect(() => {
    api.get('/stock/history/options').then((r) => setOptions(r.data)).catch(fail);
  }, []);

  useEffect(() => {
    let stale = false; // 조건을 빠르게 바꿨을 때 늦게 온 응답은 버린다
    api.get(`/stock/history?${query}`, { params: { page, size: 100 } })
      .then((r) => !stale && setData(r.data))
      .catch(fail);
    return () => { stale = true; };
  }, [query, page]);

  const change = (name) => (e) => { setFilter({ ...filter, [name]: e.target.value }); setPage(0); };

  return (
    <>
      <div className="row">
        <select aria-label="기간" value={filter.mode} onChange={change('mode')}>
          <option value="all">전체 기간</option>
          <option value="day">일별</option>
          <option value="month">월별</option>
        </select>
        {filter.mode === 'day' && <input type="date" aria-label="날짜" value={filter.day} onChange={change('day')} />}
        {filter.mode === 'month' && <input type="month" aria-label="월" value={filter.month} onChange={change('month')} />}
        <select aria-label="품목" value={filter.itemCode} onChange={change('itemCode')}>
          <option value="">전체 품목</option>
          {options.items.map((i) => <option key={i.code} value={i.code}>{i.name} ({i.code})</option>)}
        </select>
        <select aria-label="유형" value={filter.type} onChange={change('type')}>
          <option value="">전체 유형</option>
          {options.types.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
        </select>
        <a className="button" href={`/api/stock/history/excel?${query}`}>조회 결과 엑셀 받기</a>
      </div>
      <div className="row">
        <span>{data.totalElements}건</span>
        <button disabled={page === 0} onClick={() => setPage(page - 1)}>이전</button>
        <span>{page + 1} / {Math.max(data.totalPages, 1)}</span>
        <button disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>다음</button>
      </div>
      <Table head={['일시', '유형', '품목', '유통기한', '증감', '재고', '구역', '메모']}
        rows={data.content.map((h, i) => ({ key: i, cells: [dateTime(h.createdAt), h.type, h.itemName, h.expiryDate ?? '-', h.delta, h.balance, h.zone, h.memo] }))} />
    </>
  );
}
