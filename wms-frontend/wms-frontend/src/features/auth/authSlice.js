import { createSlice } from '@reduxjs/toolkit';

export const ZONES = {
  MATERIAL: { label: '자재창고', tabs: ['대시보드', '실사 조정', '품목', '입고', '생산구역 반출', '수불 이력'] },
  PRODUCTION: { label: '생산구역', tabs: ['대시보드', '실사 조정', 'BOM', '생산', '수불 이력'] },
  SHIPPING: { label: '출고장', tabs: ['대시보드', '출고', '생산구역 반출', '수불 이력'] },
  ADMIN: { label: '관리자', tabs: ['대시보드', '실사 조정', '품목', '입고', 'BOM', '생산', '출고', '생산구역 반출', '수불 이력'] },
};

// 관리자는 새로고침하면 다시 로그인
const saved = sessionStorage.getItem('zone');

const authSlice = createSlice({
  name: 'auth',
  initialState: { zone: ZONES[saved] && saved !== 'ADMIN' ? saved : 'MATERIAL' },
  reducers: {
    enter: (s, { payload }) => { s.zone = payload; sessionStorage.setItem('zone', payload); },
  },
});

export const { enter } = authSlice.actions;
export default authSlice.reducer;
