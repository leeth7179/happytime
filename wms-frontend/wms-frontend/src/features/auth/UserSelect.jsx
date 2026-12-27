import { useState } from 'react';
import { useDispatch } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { setTab } from '../../app/uiSlice';
import { enter, ZONES } from './authSlice';

export function Face({ zone }) {
  return <i className="face" style={{ background: ZONES[zone].color }}>{ZONES[zone].face}</i>;
}

export default function UserSelect() {
  const dispatch = useDispatch();
  const [gate, setGate] = useState(false);
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  const login = async (zone) => {
    try {
      await api.post('/auth/login', { zone, password });
      dispatch(setTab('재고 조회'));
      dispatch(enter(zone));
    } catch (e) {
      setError(errorMessage(e));
    }
  };
  const pick = (zone) => {
    setError('');
    if (zone === 'ADMIN') setGate(true);
    else login(zone);
  };

  return (
    <div className="who">
      <div>
        <h2>누가 사용하나요?</h2>
        <div className="people">
          {Object.entries(ZONES).map(([key, z]) => (
            <button key={key} onClick={() => pick(key)}>
              <Face zone={key} />
              <span>{z.label}<small>{z.desc}</small></span>
            </button>
          ))}
        </div>
        {gate && (
          <form className="row" onSubmit={(e) => { e.preventDefault(); login('ADMIN'); }}>
            <input type="password" inputMode="numeric" autoFocus placeholder="관리자 비밀번호" aria-label="관리자 비밀번호"
              value={password} onChange={(e) => setPassword(e.target.value)} />
            <button className="go">들어가기</button>
            <button type="button" onClick={() => { setGate(false); setError(''); }}>취소</button>
          </form>
        )}
        <p className="bad" role="alert">{error}</p>
      </div>
    </div>
  );
}
