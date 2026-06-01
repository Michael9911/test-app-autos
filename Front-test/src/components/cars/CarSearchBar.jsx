import React, { useState, useEffect } from 'react';
import Input from '../common/Input';

const CarSearchBar = ({ onSearch, placeholder = "Buscar por placa o modelo..." }) => {
  const [term, setTerm] = useState('');

  useEffect(() => {
    const delayDebounce = setTimeout(() => {
      onSearch(term);
    }, 300);
    return () => clearTimeout(delayDebounce);
  }, [term, onSearch]);

  return (
    <div className="mb-6">
      <Input
        type="search"
        placeholder={placeholder}
        value={term}
        onChange={(e) => setTerm(e.target.value)}
        className="max-w-md"
      />
    </div>
  );
};

export default CarSearchBar;