import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { say, setTab } from '../../app/uiSlice';
import { enter, ZONES } from './authSlice';

export default function ZoneSelector() {
  const dispatch = useDispatch();
  const current = useSelector((s) => s.auth.zone);
  const [zone, setZone] = useState(current);
  const [password, setPassword] = useState('');

  const login = async (e) => {
    e.preventDefault();
    try {
      await api.post('/auth/login', { zone, password });
      dispatch(enter(zone));
      dispatch(setTab('재고 조회'));
      dispatch(say({ message: `${ZONES[zone].label}(으)로 들어왔습니다` }));
      setPassword('');
    } catch (error) {
      dispatch(say({ message: errorMessage(error), bad: true }));
    }
  };

  return (
    <form className="row" onSubmit={login}>
      <label>
        구역{' '}
        <select value={zone} onChange={(e) => setZone(e.target.value)}>
          {Object.entries(ZONES).map(([key, z]) => <option key={key} value={key}>{z.label}</option>)}
        </select>
      </label>
      {zone === 'ADMIN' && (
        <input type="password" placeholder="관리자 비밀번호" value={password} onChange={(e) => setPassword(e.target.value)} />
      )}
      <button className="go">들어가기</button>
    </form>
  );
}
