export const UNIT_KEYS = ['pallet', 'box', 'cases', 'ea'];
const UNIT_NAMES = ['파레트', '박스', '케이스', '개'];
export const EMPTY_QTY = { pallet: '', box: '', cases: '', ea: '' };

/** [파레트, 박스, 케이스, 개] 하나가 몇 개인지. 0 = 사용 불가 (백엔드 Item.sizes 와 동일) */
function sizes(item) {
  if (item.boxQty == null) return [0, 0, 0, 1];
  const box = Math.max(item.caseQty, 1) * item.boxQty;
  return [box * item.palletQty, box, item.caseQty, 1];
}

export const units = (item) =>
  sizes(item)
    .map((size, i) => size && { key: UNIT_KEYS[i], label: item.boxQty == null ? item.unit : UNIT_NAMES[i] })
    .filter(Boolean);

export const toPackQty = (qty) =>
  Object.fromEntries(UNIT_KEYS.map((k) => [k, qty[k] === '' || qty[k] == null ? null : Number(qty[k])]));

export function formatQty(item, value) {
  if (value < 0) return `-${formatQty(item, -value)}`;
  if (item.boxQty == null) return `${value}${item.unit}`;
  let left = value;
  const parts = [];
  sizes(item).forEach((size, i) => {
    if (!size) return;
    const count = i === 3 ? Math.round(left * 10000) / 10000 : Math.floor(left / size);
    if (count) { parts.push(count + UNIT_NAMES[i]); left -= count * size; }
  });
  return parts.join(' ') || '0개';
}
