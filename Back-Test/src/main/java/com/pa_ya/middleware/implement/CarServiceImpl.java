package com.pa_ya.middleware.implement;

import com.pa_ya.middleware.dto.CarRequest;
import com.pa_ya.middleware.dto.CarResponse;
import com.pa_ya.middleware.entity.CarEntity;
import com.pa_ya.middleware.entity.UserEntity;
import com.pa_ya.middleware.exception.BusinessException;
import com.pa_ya.middleware.mapper.CarMapper;
import com.pa_ya.middleware.repository.CarRepository;
import com.pa_ya.middleware.repository.UserRepository;  // asumo que existe
import com.pa_ya.middleware.service.CarService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CarServiceImpl implements CarService {

    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final CarMapper carMapper;

    @Override
    @Transactional
    public CarResponse createCar(CarRequest request, Long userId) {
        log.debug("Creating car for user ID: {}", userId);

        // Validar placa única
        if (carRepository.existsByPlateNumber(request.getPlate())) {
            throw new IllegalArgumentException("La matrícula ya está registrada: " + request.getPlate());
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Usuario no encontrado con ID: " + userId));

        CarEntity car = carMapper.toEntity(request, userId);
        car.setUser(user);
        car = carRepository.save(car);

        log.info("Car created with ID: {} for user: {}", car.getId(), userId);
        return carMapper.toResponse(car);
    }

    @Override
    @Transactional
    public CarResponse updateCar(Long carId, CarRequest request, Long userId) {
        log.debug("Updating car ID: {} for user ID: {}", carId, userId);

        CarEntity car = findCarAndCheckOwnership(carId, userId);

        // Validar placa única excluyendo el propio auto
        if (!car.getPlateNumber().equals(request.getPlate()) &&
                carRepository.existsByPlateNumberAndIdNot(request.getPlate(), carId)) {
            throw new IllegalArgumentException("La matrícula ya está registrada: " + request.getPlate());
        }

        carMapper.updateEntityFromRequest(request, car);
        car = carRepository.save(car);

        log.info("Car updated: {}", carId);
        return carMapper.toResponse(car);
    }

    @Override
    @Transactional
    public void deleteCar(Long carId, Long userId) {
        log.debug("Deleting car ID: {} for user ID: {}", carId, userId);

        CarEntity car = findCarAndCheckOwnership(carId, userId);
        carRepository.delete(car);

        log.info("Car deleted: {}", carId);
    }

    @Override
    public CarResponse getCarById(Long carId, Long userId) {
        CarEntity car = findCarAndCheckOwnership(carId, userId);
        return carMapper.toResponse(car);
    }

    @Override
    public List<CarResponse> getUserCars(Long userId) {
        log.debug("Fetching cars for user ID: {} with filters", userId);

        List<CarEntity> carsPage = carRepository.findAll();
        return carsPage.stream().map(carMapper::toResponse).toList();
    }

    private CarEntity findCarAndCheckOwnership(Long carId, Long userId) {
        CarEntity car = carRepository.findById(carId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND,"Auto no encontrado con ID: " + carId));

        if (!car.getUser().getId().equals(userId)) {
            log.warn("User {} attempted to access car {} belonging to user {}", userId, carId, car.getUser().getId());
            throw new BusinessException(HttpStatus.FORBIDDEN,"No tienes permiso para acceder a este auto");
        }
        return car;
    }
}