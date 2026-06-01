package com.pa_ya.middleware.service;

import com.pa_ya.middleware.dto.CarRequest;
import com.pa_ya.middleware.dto.CarResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CarService {

    CarResponse createCar(CarRequest request, Long userId);

    CarResponse updateCar(Long carId, CarRequest request, Long userId);

    void deleteCar(Long carId, Long userId);

    CarResponse getCarById(Long carId, Long userId);

    List<CarResponse> getUserCars(Long userId);
}