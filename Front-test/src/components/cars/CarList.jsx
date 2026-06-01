import React from 'react';
import CarCard from './CarCard';
import Spinner from '../common/Spinner';

const CarList = ({ cars, loading, onEdit }) => {
  if (loading) {
    return <Spinner size="lg" className="py-12" />;
  }

  if (cars.length === 0) {
    return (
      <div className="text-center py-12 bg-white rounded-lg shadow">
        <p className="text-gray-500">No tienes autos registrados.</p>
        <p className="text-sm text-gray-400 mt-1">Agrega tu primer auto usando el botón "+ Nuevo Auto"</p>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      {cars.map(car => (
        <CarCard key={car.id} car={car} onEdit={onEdit} />
      ))}
    </div>
  );
};

export default CarList;