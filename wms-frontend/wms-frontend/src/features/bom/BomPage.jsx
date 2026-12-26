import { useState } from 'react';
import { useSelector } from 'react-redux';
import { api } from '../../api/client';
import { useAction } from '../../app/useAction';
import { ItemSelect, useItemSelect } from '../../components/fields';
import Table from '../../components/Table';
import PackSettings from './PackSettings';

function Tree({ code, name, qty, activeByParent }) {
  return (
    <div>
      {name} × {qty}
      <div className="tree">
        {activeByParent[code]?.lines.map((l) => (
          <Tree key={l.childCode} code={l.childCode} name={l.childName} qty={l.qty} activeByParent={activeByParent} />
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

  const activeByParent = Object.fromEntries(boms.filter((b) => b.active).map((b) => [b.parentCode, b]));
  const finished = useSelector((s) => s.data.dashboard.items).filter((i) => i.kind === 'FINISHED' && activeByParent[i.code]);

  const pickParent = (code) => { parent.setCode(code); setDraft(null); };
  const addLine = (e) => {
    e.preventDefault();
    if (!parent.item || !child.item || !(Number(qty) > 0)) return;
    const base = draft?.parentCode === parent.item.code ? draft.lines : [];
    const line = { childCode: child.item.code, childName: child.item.name, qty: Number(qty) };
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
        <input className="qty" type="number" min="0" step="0.001" placeholder="소요량" aria-label="소요량" value={qty} onChange={(e) => setQty(e.target.value)} />
        <button>하위 품목 담기</button>
      </form>
      {draft && (
        <>
          <Table head={['하위 품목', '소요량', '']}
            rows={draft.lines.map((l) => ({ key: l.childCode, cells: [l.childName, l.qty,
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
          b.lines.map((l) => `${l.childName} ${l.qty}`).join(', '),
          <>
            <button onClick={() => edit(b)}>수정</button>{' '}
            <button disabled={busy} onClick={() => run(() => api.post(`/boms/${b.id}/${b.active ? 'deactivate' : 'activate'}`))}>
              {b.active ? '사용 중지' : '사용'}
            </button>
          </>] }))} />
      <h2>다단계 구성</h2>
      {finished.map((i) => <Tree key={i.code} code={i.code} name={i.name} qty={1} activeByParent={activeByParent} />)}
    </>
  );
}
