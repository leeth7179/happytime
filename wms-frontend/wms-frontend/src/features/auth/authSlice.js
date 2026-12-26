import { createSlice } from '@reduxjs/toolkit';

export const ZONES = {
  WAREHOUSE: { label: '창고', tabs: ['재고 조회', '입고', '생산구역 반출', '출고', '수불 이력'] },
  PRODUCTION: { label: '생산', tabs: ['재고 조회', '생산', '수불 이력'] },
  ADMIN: { label: '관리자', tabs: ['재고 조회', '대시보드', '실사 조정', '입고', '생산구역 반출', '출고', '생산', 'BOM', '품목', '수불 이력'] },
};

// 관리자는 새로고침하면 다시 로그인
const saved = sessionStorage.getItem('zone');

const authSlice = createSlice({
  name: 'auth',
  initialState: { zone: ZONES[saved] && saved !== 'ADMIN' ? saved : 'WAREHOUSE' },
  reducers: {
    enter: (s, { payload }) => { s.zone = payload; sessionStorage.setItem('zone', payload); },
  },
});

export const { enter } = authSlice.actions;
export default authSlice.reducer;
