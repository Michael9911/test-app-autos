import React, { useState } from 'react';
import Button from '../common/Button';
import Modal from '../common/Modal';
import { useCars } from '../../hooks/useCars';

const CarCard = ({ car, onEdit }) => {
  const { removeCar } = useCars();
  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);

  const handleDelete = async () => {
    setIsDeleting(true);
    try {
      await removeCar(car.id);
      setShowDeleteModal(false);
    } catch (error) {
      console.error('Error al eliminar:', error);
    } finally {
      setIsDeleting(false);
    }
  };

  return (
    <>
      <div className="bg-white rounded-lg shadow-md overflow-hidden hover:shadow-lg transition-shadow">
        <div className="p-5">
          <div className="flex justify-between items-start">
            <h3 className="text-xl font-semibold text-gray-800">{car.brand} {car.model}</h3>
            <span className="px-2 py-1 text-xs font-medium bg-primary-100 text-primary-800 rounded-full">
              {car.year}
            </span>
          </div>
          <div className="mt-3 space-y-1 text-gray-600">
            <p><span className="font-medium">Placa:</span> {car.plate}</p>
            <p><span className="font-medium">Color:</span> {car.color}</p>
          </div>
          <div className="mt-4 flex justify-end space-x-2">
            <Button variant="secondary" onClick={() => onEdit(car)}>
              Editar
            </Button>
            <Button variant="danger" onClick={() => setShowDeleteModal(true)}>
              Eliminar
            </Button>
          </div>
        </div>
      </div>

      <Modal
        isOpen={showDeleteModal}
        onClose={() => setShowDeleteModal(false)}
        title="Confirmar eliminación"
        onConfirm={handleDelete}
        confirmText={isDeleting ? 'Eliminando...' : 'Eliminar'}
      >
        <p>¿Estás seguro de que deseas eliminar el auto <strong>{car.brand} {car.model}</strong>?</p>
        <p className="text-sm text-gray-500 mt-2">Esta acción no se puede deshacer.</p>
      </Modal>
    </>
  );
};

export default CarCard;