import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import { api, errorMessage } from '../api/client';
import { say } from './uiSlice';

const URLS = {
  dashboard: '/dashboard',
  wip: '/wip',
  boms: '/boms',
  productions: '/productions',
  capacity: '/productions/capacity',
  shipments: '/shipments',
  tanks: '/tanks',
};

/** 서버 데이터를 한 번에 새로 읽는다 (로컬 소규모 데이터 전제) */
export const refreshAll = createAsyncThunk('data/refreshAll', async (_, { dispatch }) => {
  try {
    const entries = await Promise.all(
      Object.entries(URLS).map(async ([key, url]) => [key, (await api.get(url)).data]),
    );
    return Object.fromEntries(entries);
  } catch (error) {
    dispatch(say({ message: errorMessage(error), bad: true }));
    throw error;
  }
});

const dataSlice = createSlice({
  name: 'data',
  initialState: {
    dashboard: { items: [], lowStock: [], lots: [] },
    wip: [], boms: [], productions: [], capacity: [], shipments: [], tanks: [],
  },
  reducers: {},
  extraReducers: (builder) => {
    builder.addCase(refreshAll.fulfilled, (state, { payload }) => ({ ...state, ...payload }));
  },
});

export default dataSlice.reducer;
