import { createContext, useContext, useState, useCallback } from 'react';
import * as carService from '../services/carService';

const CarContext = createContext();

export const useCars = () => useContext(CarContext);

export const CarProvider = ({ children }) => {
  const [cars, setCars] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const loadCars = useCallback(async () => {
    setLoading(true);
    try {
      const data = await carService.getCars();
      setCars(data.data);
      setError(null);
    } catch (err) {
      setError(err.response?.data?.message || 'Error al cargar autos');
    } finally {
      setLoading(false);
    }
  }, []);

  const addCar = async (carData) => {
    setLoading(true);
    try {
      const newCar = await carService.createCar(carData);
      setCars(prev => [...prev, newCar]);
      return newCar;
    } catch (err) {
      setError(err.response?.data?.message || 'Error al crear auto');
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const editCar = async (id, carData) => {
    setLoading(true);
    try {
      const updated = await carService.updateCar(id, carData);
      setCars(prev => prev.map(car => car.id === id ? updated : car));
      return updated;
    } catch (err) {
      setError(err.response?.data?.message || 'Error al actualizar auto');
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const removeCar = async (id) => {
    setLoading(true);
    try {
      await carService.deleteCar(id);
      setCars(prev => prev.filter(car => car.id !== id));
    } catch (err) {
      setError(err.response?.data?.message || 'Error al eliminar auto');
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const value = {
    cars,
    loading,
    error,
    loadCars,
    addCar,
    editCar,
    removeCar,
  };

  return <CarContext.Provider value={value}>{children}</CarContext.Provider>;
};