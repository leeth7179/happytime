import { createSlice } from '@reduxjs/toolkit';

export const ZONES = {
  WAREHOUSE: { label: '창고', face: '창', color: '#1456d9', desc: '입고, 반출, 출고',
    tabs: ['대시보드', '재고 조회', '입고', '생산구역 반출', '출고', '수불 이력'] },
  PRODUCTION: { label: '생산', face: '생', color: '#0f7b5f', desc: '생산 처리, 재고 조회',
    tabs: ['대시보드', '재고 조회', '생산', '생산 내역', '수불 이력'] },
  ADMIN: { label: '관리자', face: '관', color: '#8a3ffc', desc: '전체 메뉴, 비밀번호 필요',
    tabs: ['재고 조회', '대시보드', '실사 조정', '입고', '생산구역 반출', '출고', '생산', 'BOM', '생산 내역', '품목', '수불 이력'] },
};

// 접속할 때마다 사용자를 고른다 (zone 이 null 이면 선택 화면)
const authSlice = createSlice({
  name: 'auth',
  initialState: { zone: null },
  reducers: {
    enter: (s, { payload }) => { s.zone = payload; },
    leave: (s) => { s.zone = null; },
  },
});

export const { enter, leave } = authSlice.actions;
export default authSlice.reducer;
