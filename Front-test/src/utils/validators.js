export const validateEmail = (email) => {
  const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return re.test(email);
};

export const validatePlate = (plate) => {
  // Formato básico: 3 letras + 3 números (ej: ABC123)
  const re = /^[A-Za-z]{3}[0-9]{3}$/;
  return re.test(plate);
};

export const validateYear = (year) => {
  const currentYear = new Date().getFullYear();
  return year >= 1900 && year <= currentYear + 1;
};

export const validateRequired = (value) => {
  return value && value.trim() !== '';
};