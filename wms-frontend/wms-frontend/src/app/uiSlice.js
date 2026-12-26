import { createSlice } from '@reduxjs/toolkit';

const uiSlice = createSlice({
  name: 'ui',
  initialState: { tab: '대시보드', message: '', bad: false, busy: false },
  reducers: {
    setTab: (s, { payload }) => { s.tab = payload; s.message = ''; },
    say: (s, { payload }) => { s.message = payload.message; s.bad = !!payload.bad; },
    setBusy: (s, { payload }) => { s.busy = payload; },
  },
});

export const { setTab, say, setBusy } = uiSlice.actions;
export default uiSlice.reducer;
