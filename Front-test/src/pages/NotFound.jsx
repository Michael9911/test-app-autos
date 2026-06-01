import React from 'react';
import { Link } from 'react-router-dom';
import Button from '../components/common/Button';

const NotFound = () => {
  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50 px-4">
      <h1 className="text-9xl font-bold text-primary-600">404</h1>
      <h2 className="text-2xl font-semibold text-gray-800 mt-4">Página no encontrada</h2>
      <p className="text-gray-600 mt-2 text-center">
        Lo sentimos, la página que buscas no existe o ha sido movida.
      </p>
      <Link to="/dashboard" className="mt-6">
        <Button variant="primary">Volver al Dashboard</Button>
      </Link>
    </div>
  );
};

export default NotFound;