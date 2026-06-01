import axiosInstance from '../api/axiosInstance';
import { API_ROUTES } from '../utils/constants';

export const getCars = async () => {
  const response = await axiosInstance.get(API_ROUTES.CARS);
  console.log("RESPONDE DE LA DATA DE LOS AUTOS", response.data);
  return response.data;
};

export const getCarById = async (id) => {
  const response = await axiosInstance.get(`${API_ROUTES.CARS}/${id}`);
  return response.data;
};

export const createCar = async (carData) => {
  const response = await axiosInstance.post(API_ROUTES.CARS, carData);
  return response.data;
};

export const updateCar = async (id, carData) => {
  const response = await axiosInstance.put(`${API_ROUTES.CARS}/${id}`, carData);
  return response.data;
};

export const deleteCar = async (id) => {
  const response = await axiosInstance.delete(`${API_ROUTES.CARS}/${id}`);
  return response.data;
};