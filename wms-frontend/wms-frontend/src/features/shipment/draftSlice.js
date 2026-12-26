import { createSlice } from '@reduxjs/toolkit';

const EMPTY = { editId: null, destination: '', note: '', lines: [] };

const draftSlice = createSlice({
  name: 'draft',
  initialState: EMPTY,
  reducers: {
    setHeader: (s, { payload }) => { Object.assign(s, payload); },
    addLine: (s, { payload }) => {
      const same = s.lines.find((l) => l.itemCode === payload.itemCode && l.lot === payload.lot);
      if (same) same.qty += payload.qty;
      else s.lines.push(payload);
    },
    removeLine: (s, { payload }) => { s.lines.splice(payload, 1); },
    load: (_, { payload }) => ({
      editId: payload.id,
      destination: payload.destination,
      note: payload.note,
      lines: payload.lines.map(({ itemCode, qty, lot }) => ({ itemCode, qty, lot })),
    }),
    clear: () => EMPTY,
  },
});

export const { setHeader, addLine, removeLine, load, clear } = draftSlice.actions;
export default draftSlice.reducer;
