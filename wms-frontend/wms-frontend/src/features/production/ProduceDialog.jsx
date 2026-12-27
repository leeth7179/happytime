import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { api, errorMessage } from '../../api/client';
import { say } from '../../app/uiSlice';
import { useAction } from '../../app/useAction';
import { ExpiryInput, PackInputs } from '../../components/fields';
import Modal from '../../components/Modal';
import { EMPTY_QTY, formatQty, toPackQty } from '../../components/pack';
import Table from '../../components/Table';

export default function ProduceDialog({ item, onClose }) {
  const dispatch = useDispatch();
  const { message, bad } = useSelector((s) => s.ui);
  const { run, busy } = useAction();
  const [qty, setQty] = useState(EMPTY_QTY);
  const [expiry, setExpiry] = useState('');
  const [memo, setMemo] = useState('');
  const [preview, setPreview] = useState(null);

  const body = () => ({ itemCode: item.code, qty: toPackQty(qty), expiryDate: expiry || null, memo });
  const check = async () => {
    try {
      setPreview((await api.post('/productions/preview', body())).data);
      dispatch(say({ message: '' }));
    } catch (error) {
      setPreview(null);
      dispatch(say({ message: errorMessage(error), bad: true }));
    }
  };
  const complete = async (e) => {
    e.preventDefault();
    if (await run(() => api.post('/productions', body()))) onClose();
  };

  return (
    <Modal title={`${item.name} 생산`} onClose={onClose}>
      <form onSubmit={complete}>
        <p>생산한 수량</p>
        <div className="row"><PackInputs item={item} value={qty} onChange={(v) => { setQty(v); setPreview(null); }} /></div>
        <div className="row">
          <ExpiryInput value={expiry} onChange={(v) => { setExpiry(v); setPreview(null); }} />
          <input placeholder="메모 (자재 부족 시 필수)" aria-label="메모" maxLength={200} value={memo} onChange={(e) => setMemo(e.target.value)} />
        </div>
        {preview && (
          <>
            <p>완료 {formatQty(item, preview.qty)} 중 신규 생산 {formatQty(item, preview.newQty)} (같은 유통기한의 생산구역 재고는 제외)</p>
            <Table head={['자재', '필요', '사용 가능', '부족']}
              rows={preview.materials.map((m) => ({ key: m.itemCode, cells: [m.itemName, m.required, m.usable,
                <span className={m.shortage > 0 ? 'bad' : ''}>{m.shortage}</span>] }))} />
          </>
        )}
        {bad && message && <p className="bad" role="alert">{message}</p>}
        <div className="row">
          <button className="go" disabled={busy}>생산 완료</button>
          <button type="button" onClick={check}>필요 자재 확인</button>
          <button type="button" onClick={onClose}>닫기</button>
        </div>
      </form>
    </Modal>
  );
}
