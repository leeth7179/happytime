import { configureStore } from '@reduxjs/toolkit';
import { api } from '../api/client';
import auth from '../features/auth/authSlice';
import data from './dataSlice';
import ui from './uiSlice';
import draft from '../features/shipment/draftSlice';

export const store = configureStore({ reducer: { auth, data, ui, draft } });

// 재고를 바꾸는 요청에 현재 구역을 실어 보낸다
api.interceptors.request.use((config) => {
  config.headers['X-Zone'] = store.getState().auth.zone;
  return config;
});
