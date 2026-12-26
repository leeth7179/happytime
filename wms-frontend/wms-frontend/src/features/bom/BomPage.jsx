import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { ItemSelect, useItemSelect } from '../../components/fields';
import Table from '../../components/Table';
import PackSettings from './PackSettings';

const basis = (l) => `${l.baseQty} ${l.baseUnit}`;

function Tree({ code, name, label, activeByParent }) {
  return (
    <div>
      {name} {label}
      <div className="tree">
        {activeByParent[code]?.lines.map((l) => (
          <Tree key={l.childCode} code={l.childCode} name={l.childName}
            label={`${l.qty}${l.unit} / ${basis(l)}`} activeByParent={activeByParent} />
        ))}
      </div>
    </div>
  );
}

export default function BomPage() {
  const boms = useSelector((s) => s.data.boms);
  const parent = useItemSelect((i) => i.kind !== 'MATERIAL');
  const child = useItemSelect((i) => i.kind !== 'FINISHED');
  const { run, busy } = useAction();
  const [draft, setDraft] = useState(null); // { parentCode, parentName, lines }
  const [qty, setQty] = useState('');
  const [baseQty, setBaseQty] = useState('1');
  const [baseUnit, setBaseUnit] = useState('EA');

  const activeByParent = Object.fromEntries(boms.filter((b) => b.active).map((b) => [b.parentCode, b]));
  const finished = useSelector((s) => s.data.dashboard.items).filter((i) => i.kind === 'FINISHED' && activeByParent[i.code]);

  const pickParent = (code) => { parent.setCode(code); setDraft(null); };
  const addLine = (e) => {
    e.preventDefault();
    if (!parent.item || !child.item || !(Number(qty) > 0) || !(Number(baseQty) > 0)) return;
    const base = draft?.parentCode === parent.item.code ? draft.lines : [];
    const line = {
      childCode: child.item.code, childName: child.item.name, unit: child.item.unit,
      qty: Number(qty), baseQty: Number(baseQty), baseUnit,
    };
    setDraft({
      parentCode: parent.item.code,
      parentName: parent.item.name,
      lines: [...base.filter((l) => l.childCode !== line.childCode), line],
    });
    setQty('');
  };
  const edit = (b) => { parent.setCode(b.parentCode); setDraft({ parentCode: b.parentCode, parentName: b.parentName, lines: b.lines }); };
  const save = async () => { if (await run(() => api.post('/boms', draft), 'BOM을 저장했습니다')) setDraft(null); };

  return (
    <>
      <h2>{draft ? `${draft.parentName} BOM (저장하면 새 버전)` : 'BOM 등록'}</h2>
      <form className="row" onSubmit={addLine}>
        상위 <ItemSelect {...parent} setCode={pickParent} label="상위 품목" />
        하위 <ItemSelect {...child} label="하위 품목" />
        <input className="qty" type="number" min="0" step="0.0001" placeholder="소요량" aria-label="소요량" value={qty} onChange={(e) => setQty(e.target.value)} />
        <label>기준 <input className="qty" type="number" min="0" step="any" aria-label="기준 수량" value={baseQty} onChange={(e) => setBaseQty(e.target.value)} /></label>
        <select aria-label="기준 단위" value={baseUnit} onChange={(e) => setBaseUnit(e.target.value)}>
          {['EA', 'CASE', 'BOX', 'PALLET'].map((u) => <option key={u}>{u}</option>)}
        </select>
        <button>하위 품목 담기</button>
      </form>
      {draft && (
        <>
          <Table head={['하위 품목', '소요량', '기준 단위(모수량/단위)', '']}
            rows={draft.lines.map((l) => ({ key: l.childCode, cells: [l.childName, `${l.qty}${l.unit}`, basis(l),
              <button onClick={() => setDraft({ ...draft, lines: draft.lines.filter((x) => x.childCode !== l.childCode) })}>빼기</button>] }))} />
          <div className="row">
            <button className="go" disabled={busy || !draft.lines.length} onClick={save}>BOM 저장</button>
            <button onClick={() => setDraft(null)}>작성 취소</button>
          </div>
        </>
      )}
      <PackSettings />
      <h2>버전 목록</h2>
      <Table head={['품목', '버전', '상태', '구성', '']}
        rows={boms.map((b) => ({ key: b.id, cells: [b.parentName, `v${b.version}`, b.active ? '사용중' : '중지',
          b.lines.map((l) => <div key={l.childCode}>{l.childName} {l.qty}{l.unit} (기준: {basis(l)})</div>),
          <>
            <button onClick={() => edit(b)}>수정</button>{' '}
            <button disabled={busy} onClick={() => run(() => api.post(`/boms/${b.id}/${b.active ? 'deactivate' : 'activate'}`))}>
              {b.active ? '사용 중지' : '사용'}
            </button>
          </>] }))} />
      <h2>다단계 구성</h2>
      {finished.map((i) => <Tree key={i.code} code={i.code} name={i.name} activeByParent={activeByParent} />)}
    </>
  );
}
