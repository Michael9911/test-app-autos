package com.pa_ya.middleware.mapper;

import com.pa_ya.middleware.dto.CarRequest;
import com.pa_ya.middleware.dto.CarResponse;
import com.pa_ya.middleware.entity.CarEntity;
import org.springframework.stereotype.Component;

@Component
public class CarMapper {

    public CarEntity toEntity(CarRequest request, Long userId) {
        return CarEntity.builder()
                .brand(request.getBrand())
                .model(request.getModel())
                .year(request.getYear())
                .plateNumber(request.getPlate())
                .color(request.getColor())
                .userId(userId)
                .build();
    }

    public CarResponse toResponse(CarEntity car) {
        return CarResponse.builder()
                .id(car.getId())
                .brand(car.getBrand())
                .model(car.getModel())
                .year(car.getYear())
                .plate(car.getPlateNumber())
                .color(car.getColor())
                .createdAt(car.getCreatedAt())
                .build();
    }

    public void updateEntityFromRequest(CarRequest request, CarEntity car) {
        car.setBrand(request.getBrand());
        car.setModel(request.getModel());
        car.setYear(request.getYear());
        car.setPlateNumber(request.getPlate());
        car.setColor(request.getColor());
    }
}