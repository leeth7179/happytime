import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import Modal from '../../components/Modal';

function TankDialog({ tank, onClose }) {
  const materials = useSelector((s) => s.data.dashboard.items).filter((i) => i.kind === 'MATERIAL');
  const { run, busy } = useAction();
  const [itemCode, setItemCode] = useState(tank.itemCode ?? '');
  const [capacity, setCapacity] = useState(tank.capacity);

  const save = async (e) => {
    e.preventDefault();
    const body = { itemCode: itemCode || null, capacity: Number(capacity) };
    if (await run(() => api.put(`/tanks/${tank.slot}`, body), '저장했습니다')) onClose();
  };

  return (
    <Modal title={`${tank.slot}번 탱크 설정`} onClose={onClose}>
      <form onSubmit={save}>
        <div className="row">
          <label>자재{' '}
            <select value={itemCode} onChange={(e) => setItemCode(e.target.value)}>
              <option value="">비우기</option>
              {materials.map((i) => <option key={i.code} value={i.code}>{i.name} ({i.unit})</option>)}
            </select>
          </label>
          <label>탱크 용량 <input type="number" min="1" step="any" required value={capacity} onChange={(e) => setCapacity(e.target.value)} /></label>
        </div>
        <div className="row">
          <button className="go" disabled={busy}>저장</button>
          <button type="button" onClick={onClose}>닫기</button>
        </div>
      </form>
    </Modal>
  );
}

export default function Tanks() {
  const tanks = useSelector((s) => s.data.tanks);
  const admin = useSelector((s) => s.auth.zone === 'ADMIN');
  const [editing, setEditing] = useState(null);

  return (
    <>
      <h2>식품 저장탱크</h2>
      <div className="tanks">
        {tanks.map((t) => {
          const filled = Boolean(t.itemCode);
          const percent = filled ? (t.qty / t.capacity) * 100 : 0;
          const shown = Math.round(percent * 10) / 10;
          return (
            <article key={t.slot} className="tank">
              <h3>{t.slot}번 탱크</h3>
              <b>{filled ? t.itemName : '비어 있음'}</b>
              <div className={percent < 20 ? 'vessel low' : 'vessel'} role="img" aria-label={filled ? `${shown}% 차 있음` : '자재 미설정'}>
                <div className="fill" style={{ height: `${Math.max(0, Math.min(100, percent))}%` }} />
                <span>{filled ? `${shown}%` : '-'}</span>
              </div>
              <p>{filled ? `${t.qty.toLocaleString()} / ${t.capacity.toLocaleString()}${t.unit}` : '자재를 설정하세요'}</p>
              {percent > 100 && <p className="bad">용량 초과</p>}
              {filled && t.qty < 0 && <p className="bad">재고 음수</p>}
              {admin && <button onClick={() => setEditing(t)}>설정</button>}
            </article>
          );
        })}
      </div>
      {editing && <TankDialog tank={editing} onClose={() => setEditing(null)} />}
    </>
  );
}
