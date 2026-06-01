import { useCars as useCarsContext } from '../store/CarContext';

export const useCars = () => {
  return useCarsContext();
};