export const API_ROUTES = {
  LOGIN: '/auth/login',
  REGISTER: '/auth/register',
  REVOKE: '/auth/revoke',
  CARS: '/cars',
};

export const APP_ROUTES = {
  LOGIN: '/login',
  REGISTER: '/register',
  DASHBOARD: '/dashboard',
  NEW_CAR: '/cars/new',
  EDIT_CAR: '/cars/:id/edit',
};

export const CAR_FIELDS = {
  BRAND: 'brand',
  MODEL: 'model',
  YEAR: 'year',
  PLATE: 'plate',
  COLOR: 'color',
};

export const MESSAGES = {
  LOGIN_SUCCESS: 'Inicio de sesión exitoso',
  REGISTER_SUCCESS: 'Usuario registrado correctamente',
  CAR_CREATED: 'Auto agregado correctamente',
  CAR_UPDATED: 'Auto actualizado correctamente',
  CAR_DELETED: 'Auto eliminado correctamente',
  ERROR_GENERIC: 'Ocurrió un error. Intenta de nuevo',
};