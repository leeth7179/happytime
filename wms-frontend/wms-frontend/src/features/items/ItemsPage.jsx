import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import Table from '../../components/Table';

const EMPTY = { code: '', name: '', kind: 'MATERIAL', unit: '', safetyStock: '', note: '' };
const KINDS = { MATERIAL: '자재', SEMI: '반제품', FINISHED: '완제품' };

export default function ItemsPage() {
  const items = useSelector((s) => s.data.dashboard.items);
  const { run, busy } = useAction();
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(false);
  const [confirming, setConfirming] = useState(null);

  const field = (name, label, props = {}) => (
    <input placeholder={label} aria-label={label} value={form[name]} {...props}
      onChange={(e) => setForm({ ...form, [name]: e.target.value })} />
  );
  const close = () => { setForm(EMPTY); setEditing(false); };

  const submit = async (e) => {
    e.preventDefault();
    const body = { ...form, safetyStock: Number(form.safetyStock) || 0 };
    const ok = await run(() => (editing ? api.put(`/items/${encodeURIComponent(form.code)}`, body) : api.post('/items', body)));
    if (ok) close();
  };

  const edit = (i) => {
    setForm({ code: i.code, name: i.name, kind: i.kind, unit: i.unit, safetyStock: i.safetyStock, note: i.note });
    setEditing(true);
  };

  const remove = async (code) => {
    if (confirming !== code) return setConfirming(code);
    setConfirming(null);
    await run(() => api.delete(`/items/${encodeURIComponent(code)}`), '삭제했습니다');
  };

  const upload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const data = new FormData();
    data.append('file', file);
    await run(() => api.post('/items/excel', data), (r) => `${r.count}건 등록했습니다`);
    e.target.value = '';
  };

  return (
    <>
      <h2>{editing ? '품목 수정' : '품목 등록'}</h2>
      <form className="row" onSubmit={submit}>
        {editing && <b>품목코드 {form.code}</b>}
        {field('name', '품명', { required: true })}
        <select aria-label="구분" value={form.kind} onChange={(e) => setForm({ ...form, kind: e.target.value })}>
          {Object.entries(KINDS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        {field('unit', '단위')}
        {field('safetyStock', '안전재고', { type: 'number', min: 0, step: 'any' })}
        {field('note', '메모', { maxLength: 300 })}
        <button className="go" disabled={busy}>{editing ? '수정 저장' : '등록'}</button>
        {editing && <button type="button" onClick={close}>취소</button>}
      </form>
      <p>품목코드는 자동으로 만들어집니다.</p>
      <h2>엑셀 업로드</h2>
      <p>첫 줄 제목: 품명, 구분, 단위, 안전재고, 메모</p>
      <input type="file" accept=".xlsx,.xls" onChange={upload} disabled={busy} />
      <Table head={['코드', '품명', '구분', '단위', '안전재고', '메모', '']}
        rows={items.map((i) => ({ key: i.code, cells: [i.code, i.name, i.kindLabel, i.unit, i.safetyStock, i.note,
          <>
            <button onClick={() => edit(i)}>수정</button>{' '}
            <button disabled={busy} onClick={() => remove(i.code)}>{confirming === i.code ? '삭제 확인' : '삭제'}</button>
          </>] }))} />
    </>
  );
}
