import axios from 'axios';

const BASE = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '');

export const api = axios.create({ baseURL: BASE });

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('p360_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export type Order = {
  id?: number;
  customerName: string;
  productSku: string;
  quantity: number;
  total: number;
  status?: string;
};

export type Product = {
  id?: number;
  sku: string;
  name: string;
  price: number;
  stock: number;
};
