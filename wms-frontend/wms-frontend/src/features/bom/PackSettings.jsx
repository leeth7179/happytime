import { useState } from 'react';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { ItemSelect, useItemSelect } from '../../components/fields';
import Table from '../../components/Table';

const EMPTY = { caseQty: '', boxQty: '', palletQty: '' };

export default function PackSettings() {
  const select = useItemSelect();
  const { run, busy } = useAction();
  const [form, setForm] = useState(EMPTY);
  const input = (name, label) => (
    <input type="number" min="0" step="1" placeholder={label} aria-label={label} value={form[name]}
      onChange={(e) => setForm({ ...form, [name]: e.target.value })} />
  );
  const submit = async (e) => {
    e.preventDefault();
    const body = Object.fromEntries(Object.entries(form).map(([k, v]) => [k, Number(v)]));
    if (await run(() => api.put(`/items/${encodeURIComponent(select.item.code)}/pack`, body))) setForm(EMPTY);
  };

  return (
    <>
      <h2>포장 단위 설정</h2>
      <p>케이스가 없는 품목은 케이스당 제품 수를 비우고, 박스당 칸에 개수를 입력합니다.</p>
      <form className="row" onSubmit={submit}>
        <ItemSelect {...select} />
        {input('caseQty', '케이스당 제품 수')}
        {input('boxQty', '박스당 케이스 수')}
        {input('palletQty', '파레트당 박스 수')}
        <button className="go" disabled={busy || !select.item}>포장 단위 저장</button>
      </form>
      <Table head={['품목', '케이스', '박스', '파레트']}
        rows={select.items.filter((i) => i.boxQty != null).map((i) => ({ key: i.code, cells: [i.name,
          i.caseQty ? `${i.caseQty}개` : '없음', `${i.boxQty}${i.caseQty ? '케이스' : '개'}`, `${i.palletQty}박스`] }))} />
    </>
  );
}
