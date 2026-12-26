import axios from 'axios';

export const api = axios.create({ baseURL: '/api' });

export const errorMessage = (error) =>
  error.response?.data?.message ?? '처리할 수 없습니다. 백엔드 서버가 켜져 있는지 확인하세요';
