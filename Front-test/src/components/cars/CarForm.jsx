import React, { useState, useEffect } from 'react';
import Input from '../common/Input';
import Button from '../common/Button';
import { useForm } from '../../hooks/useForm';
import { validatePlate, validateYear, validateRequired } from '../../utils/validators';

const CarForm = ({ initialData, onSubmit, isSubmitting, submitText = 'Guardar' }) => {
  const { values, errors, handleChange, setFieldError, resetForm } = useForm({
    brand: '',
    model: '',
    year: new Date().getFullYear(),
    plate: '',
    color: '',
  });

  useEffect(() => {
    if (initialData) {
      Object.keys(initialData).forEach(key => {
        if (values.hasOwnProperty(key)) {
          setFieldError(key, '');
        }
      });
      // Actualizar valores manualmente
      resetForm();
      // Aquí deberías setear los valores - simplificado:
      for (const key in initialData) {
        if (values.hasOwnProperty(key)) {
          values[key] = initialData[key];
        }
      }
    }
  }, [initialData]);

  const validateForm = () => {
    let isValid = true;
    
    if (!validateRequired(values.brand)) {
      setFieldError('brand', 'La marca es requerida');
      isValid = false;
    }
    if (!validateRequired(values.model)) {
      setFieldError('model', 'El modelo es requerido');
      isValid = false;
    }
    if (!validateYear(parseInt(values.year))) {
      setFieldError('year', 'Año inválido (1900 - año actual +1)');
      isValid = false;
    }
    if (!validatePlate(values.plate.toUpperCase())) {
      setFieldError('plate', 'Placa inválida (formato: ABC123)');
      isValid = false;
    }
    if (!validateRequired(values.color)) {
      setFieldError('color', 'El color es requerido');
      isValid = false;
    }
    
    return isValid;
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (validateForm()) {
      onSubmit({
        ...values,
        plate: values.plate.toUpperCase(),
        year: parseInt(values.year),
      });
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <Input
        label="Marca"
        name="brand"
        value={values.brand}
        onChange={handleChange}
        error={errors.brand}
        required
        placeholder="Ej: Toyota"
      />
      <Input
        label="Modelo"
        name="model"
        value={values.model}
        onChange={handleChange}
        error={errors.model}
        required
        placeholder="Ej: Corolla"
      />
      <Input
        label="Año"
        name="year"
        type="number"
        value={values.year}
        onChange={handleChange}
        error={errors.year}
        required
        placeholder="2024"
      />
      <Input
        label="Placa"
        name="plate"
        value={values.plate}
        onChange={handleChange}
        error={errors.plate}
        required
        placeholder="ABC123"
        maxLength={6}
      />
      <Input
        label="Color"
        name="color"
        value={values.color}
        onChange={handleChange}
        error={errors.color}
        required
        placeholder="Ej: Rojo"
      />
      <div className="pt-2">
        <Button type="submit" variant="primary" isLoading={isSubmitting} className="w-full">
          {submitText}
        </Button>
      </div>
    </form>
  );
};

export default CarForm;