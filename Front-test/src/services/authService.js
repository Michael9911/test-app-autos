import axiosInstance from '../api/axiosInstance';
import { API_ROUTES } from '../utils/constants';

export const register = async (userData) => {
  const response = await axiosInstance.post(API_ROUTES.REGISTER, userData);
  return response.data;
};

export const login = async (credentials) => {
  const response = await axiosInstance.post(API_ROUTES.LOGIN, credentials);
  console.log('Login response:', response.data); // Debugging log
  if (response.data.accessToken) {
    localStorage.setItem(import.meta.env.VITE_TOKEN_KEY, response.data.accessToken);
  }
  return response.data;
};

export const logout = async () => {
  try {
    await axiosInstance.post(API_ROUTES.REVOKE);
  } catch (error) {
    console.error('Error al revocar refresh token:', error.response?.status, error.response?.data);
  } finally {
    localStorage.removeItem(import.meta.env.VITE_TOKEN_KEY);
  }
};