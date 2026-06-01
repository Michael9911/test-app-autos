import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCars } from '../hooks/useCars';
import CarList from '../components/cars/CarList';
import CarSearchBar from '../components/cars/CarSearchBar';
import Button from '../components/common/Button';
import Modal from '../components/common/Modal';
import CarForm from '../components/cars/CarForm';
import Toast from '../components/common/Toast';

const Dashboard = () => {
  const { cars, loading, loadCars, addCar, editCar } = useCars();
  const [filteredCars, setFilteredCars] = useState([]);
  const [showModal, setShowModal] = useState(false);
  const [editingCar, setEditingCar] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [toast, setToast] = useState(null);
  const [hasLoaded, setHasLoaded] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
  if (!hasLoaded) {
    loadCars();
    setHasLoaded(true);
  }
}, [loadCars, hasLoaded]);

  useEffect(() => {
    setFilteredCars(cars);
  }, [cars]);

  const handleSearch = (term) => {
    if (!term.trim()) {
      setFilteredCars(cars);
    } else {
      const lowerTerm = term.toLowerCase();
      const filtered = cars.filter(car => 
        car.plate.toLowerCase().includes(lowerTerm) || 
        car.model.toLowerCase().includes(lowerTerm)
      );
      setFilteredCars(filtered);
    }
  };

  const handleAddNew = () => {
    setEditingCar(null);
    setShowModal(true);
  };

  const handleEdit = (car) => {
    setEditingCar(car);
    setShowModal(true);
  };

  const handleSubmit = async (carData) => {
    setIsSubmitting(true);
    try {
      if (editingCar) {
        await editCar(editingCar.id, carData);
        setToast({ message: 'Auto actualizado correctamente', type: 'success' });
      } else {
        await addCar(carData);
        setToast({ message: 'Auto agregado correctamente', type: 'success' });
      }
      setShowModal(false);
      loadCars();
    } catch (error) {
      setToast({ message: error.message || 'Error al guardar', type: 'error' });
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-100">
      <div className="max-w-7xl mx-auto py-6 sm:px-6 lg:px-8">
        <div className="flex justify-between items-center mb-6 flex-wrap gap-4">
          <h1 className="text-2xl font-bold text-gray-900">Mi Flota de Autos</h1>
          <Button variant="primary" onClick={handleAddNew}>
            + Nuevo Auto
          </Button>
        </div>

        <CarSearchBar onSearch={handleSearch} />

        <CarList cars={filteredCars} loading={loading} onEdit={handleEdit} />

        <Modal
          isOpen={showModal}
          onClose={() => setShowModal(false)}
          title={editingCar ? 'Editar Auto' : 'Agregar Nuevo Auto'}
          showConfirm={false}
        >
          <CarForm
            initialData={editingCar || undefined}
            onSubmit={handleSubmit}
            isSubmitting={isSubmitting}
            submitText={editingCar ? 'Actualizar' : 'Crear'}
          />
        </Modal>

        {toast && (
          <Toast
            message={toast.message}
            type={toast.type}
            onClose={() => setToast(null)}
          />
        )}
      </div>
    </div>
  );
};

export default Dashboard;