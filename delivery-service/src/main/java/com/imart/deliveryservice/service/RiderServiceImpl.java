package com.imart.deliveryservice.service;

import com.imart.deliveryservice.dto.LocationUpdateRequest;
import com.imart.deliveryservice.dto.RiderRequest;
import com.imart.deliveryservice.dto.RiderResponse;
import com.imart.deliveryservice.entity.Rider;
import com.imart.deliveryservice.enums.RiderStatus;
import com.imart.deliveryservice.exception.InvalidStateTransitionException;
import com.imart.deliveryservice.exception.RiderNotFoundException;
import com.imart.deliveryservice.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiderServiceImpl implements RiderService {

    private final RiderRepository riderRepository;
    private final RiderPoolService riderPoolService;
    private final RiderLocationService riderLocationService;

    @Override
    @Transactional
    public RiderResponse registerRider(RiderRequest request) {

        if (riderRepository.existsRiderByPhone(request.phone())) {
            throw new IllegalArgumentException("Rider is already registered with phone: " + request.phone());
        }

        Rider rider = Rider.builder()
                .name(request.name())
                .phone(request.phone())
                .vehicleType(request.vehicleType())
                .status(RiderStatus.OFFLINE)
                .darkStoreId(UUID.fromString(request.darkStoreId()))
                .build();
        return toResponse(riderRepository.save(rider));
    }

    @Override
    @Transactional(readOnly = true)
    public RiderResponse getRider(UUID riderId) {
        return toResponse(findRider(riderId));
    }

    @Override
    @Transactional
    public RiderResponse goOnline(UUID riderId, UUID darkStoreId) {
        Rider rider = findRider(riderId);

        // Only OFFLINE or just-delivered riders can go online
        if (rider.getStatus() != RiderStatus.OFFLINE) {
            throw new InvalidStateTransitionException(
                    rider.getStatus().name(), RiderStatus.AVAILABLE.name()
            );
        }

        rider.setStatus(RiderStatus.AVAILABLE);
        rider.setDarkStoreId(darkStoreId);
        riderRepository.save(rider);

        // Add to FIFO pool — score = current timestamp
        riderPoolService.addRiderToPool(darkStoreId.toString(), riderId.toString());

        log.info("Rider {} is now AVAILABLE at darkStore {}", riderId, darkStoreId);
        return toResponse(rider);
    }

    @Override
    @Transactional
    public RiderResponse goOffline(UUID riderId) {
        Rider rider = findRider(riderId);

        // Can only go offline from AVAILABLE — not mid-delivery
        if (rider.getStatus() != RiderStatus.AVAILABLE) {
            throw new InvalidStateTransitionException(
                    rider.getStatus().name(), RiderStatus.OFFLINE.name()
            );
        }

        // Remove from FIFO pool
        if (rider.getDarkStoreId() != null) {
            riderPoolService.removeRiderFromPool(
                    rider.getDarkStoreId().toString(), riderId.toString()
            );
        }

        // Remove live location from Redis
        riderLocationService.removeLocation(riderId.toString());

        rider.setStatus(RiderStatus.OFFLINE);
        rider.setDarkStoreId(null);
        riderRepository.save(rider);

        log.info("Rider {} is now OFFLINE", riderId);
        return toResponse(rider);
    }

    @Override
    public void updateLocation(UUID riderId, UUID orderId, LocationUpdateRequest request) {
        // Validate rider exists
        findRider(riderId);
        // Update Redis GEO + broadcast via WebSocket
        riderLocationService.updateLocation(
                riderId.toString(), orderId.toString(), request.latitude(), request.longitude()
        );
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Rider findRider(UUID riderId) {
        return riderRepository.findById(riderId)
                .orElseThrow(() -> new RiderNotFoundException(riderId.toString()));
    }

    private RiderResponse toResponse(Rider rider) {
        return new RiderResponse(
                rider.getId(),
                rider.getName(),
                rider.getPhone(),
                rider.getDarkStoreId(),
                rider.getStatus(),
                rider.getVehicleType()
        );
    }
}
