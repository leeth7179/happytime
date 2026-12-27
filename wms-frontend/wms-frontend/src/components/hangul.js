const CHO = 'ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ';
// 겹자음으로 입력되면 두 초성으로 나눈다
const SPLIT = { ㄳ: 'ㄱㅅ', ㄵ: 'ㄴㅈ', ㄶ: 'ㄴㅎ', ㄺ: 'ㄹㄱ', ㄻ: 'ㄹㅁ', ㄼ: 'ㄹㅂ', ㅄ: 'ㅂㅅ' };

const choOf = (c) => {
  const x = c.charCodeAt(0) - 44032;
  return x >= 0 && x < 11172 ? CHO[Math.floor(x / 588)] : c;
};
const normalize = (s) => s.toLowerCase().replace(/\s/g, '');

/** 품명 부분 검색. 초성도 된다 (예: ㅍㄷ → 퐁듀) */
export function match(name, query) {
  const n = [...normalize(name)];
  const q = [...normalize(query).replace(/[ㄳㄵㄶㄺㄻㄼㅄ]/g, (c) => SPLIT[c])];
  return !q.length || n.some((_, s) => q.every((c, j) =>
    n[s + j] !== undefined && (n[s + j] === c || (CHO.includes(c) && choOf(n[s + j]) === c))));
}
