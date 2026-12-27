import { useState } from 'react';
import { useSelector } from 'react-redux';
import { formatQty, units } from './pack';

/** 품목 선택 상태. 고른 값이 없거나 사라지면 첫 품목 */
export function useItemSelect(filter = () => true) {
  const items = useSelector((s) => s.data.dashboard.items).filter(filter);
  const [code, setCode] = useState('');
  const item = items.find((i) => i.code === code) ?? items[0];
  return { items, item, setCode };
}

export function ItemSelect({ items, item, setCode, label = '품목' }) {
  return (
    <select aria-label={label} value={item?.code ?? ''} onChange={(e) => setCode(e.target.value)}>
      {items.map((i) => <option key={i.code} value={i.code}>{i.name} ({i.stockQty}{i.unit})</option>)}
    </select>
  );
}

export function PackInputs({ item, value, onChange }) {
  if (!item) return null;
  return units(item).map(({ key, label }) => (
    <input key={key} className="qty" type="number" min="0" step="any" placeholder={label} aria-label={label}
      value={value[key]} onChange={(e) => onChange({ ...value, [key]: e.target.value })} />
  ));
}

/** 품목의 유통기한별 재고. 유통기한이 전혀 없는 품목은 총재고 한 줄 */
export function lotsOf(item, lots) {
  const own = lots.filter((l) => l.itemCode === item.code);
  if (own.length) return own;
  return item.stockQty !== 0 ? [{ itemCode: item.code, expiryDate: null, qty: item.stockQty }] : [];
}

export function LotSelect({ item, value, onChange }) {
  const lots = useSelector((s) => s.data.dashboard.lots);
  if (!item) return null;
  return (
    <select aria-label="유통기한" value={value} onChange={(e) => onChange(e.target.value)}>
      <option value="AUTO">유통기한 자동 (빠른 순)</option>
      {lotsOf(item, lots).filter((l) => l.qty > 0).map((l) => (
        <option key={l.expiryDate ?? 'NONE'} value={l.expiryDate ?? 'NONE'}>
          {l.expiryDate ?? '유통기한 없음'} / {formatQty(item, l.qty)}
        </option>
      ))}
    </select>
  );
}

export const ExpiryInput = ({ value, onChange }) => (
  <label>유통기한(선택) <input type="date" value={value} onChange={(e) => onChange(e.target.value)} /></label>
);

export const dateTime = (v) => new Date(v).toLocaleString('ko-KR');
