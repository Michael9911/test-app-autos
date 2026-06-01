package com.pa_ya.middleware.controller;

import com.pa_ya.middleware.dto.ApiResponse;
import com.pa_ya.middleware.dto.CarRequest;
import com.pa_ya.middleware.dto.CarResponse;
import com.pa_ya.middleware.service.CarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@Slf4j
@RequestMapping("/api/v1/mdl/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService carService;

    @PostMapping
    public ResponseEntity<ApiResponse<CarResponse>> createCar(
            @Valid @RequestBody CarRequest request,
            @AuthenticationPrincipal Long userId) {  // o inyecta directamente desde SecurityContextHolder
        CarResponse response = carService.createCar(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<CarResponse>builder()
                        .success(true)
                        .message("Auto creado exitosamente")
                        .data(response)
                        .status(HttpStatus.CREATED.value())
                        .timestamp(Instant.now())
                        .build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CarResponse>> updateCar(
            @PathVariable Long id,
            @Valid @RequestBody CarRequest request,
            @AuthenticationPrincipal Long userId) {

        CarResponse response = carService.updateCar(id, request, userId);
        return ResponseEntity.ok(ApiResponse.<CarResponse>builder()
                .success(true)
                .message("Auto actualizado correctamente")
                .data(response)
                .status(HttpStatus.OK.value())
                .timestamp(Instant.now())
                .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long userId) {

        carService.deleteCar(id, userId);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Auto eliminado correctamente")
                .status(HttpStatus.OK.value())
                .timestamp(Instant.now())
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CarResponse>> getCarById(
            @PathVariable Long id,
            @AuthenticationPrincipal Long userId) {

        CarResponse response = carService.getCarById(id, userId);
        return ResponseEntity.ok(ApiResponse.<CarResponse>builder()
                .success(true)
                .message("Auto recuperado exitosamente")
                .data(response)
                .status(HttpStatus.OK.value())
                .timestamp(Instant.now())
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CarResponse>>> getUserCars(
            @AuthenticationPrincipal Long userId) {

        List<CarResponse> carsPage = carService.getUserCars(userId);

        return ResponseEntity.ok(ApiResponse.<List<CarResponse>>builder()
                .success(true)
                .message("Lista de autos obtenida correctamente")
                .data(carsPage)
                .status(HttpStatus.OK.value())
                .timestamp(Instant.now())
                .build());
    }
}