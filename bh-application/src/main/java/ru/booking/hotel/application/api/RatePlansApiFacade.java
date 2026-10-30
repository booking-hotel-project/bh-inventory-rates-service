package ru.booking.hotel.application.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.RatePlansApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRatePlanRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RatePlanResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRatePlanRequest;
import ru.booking.hotel.application.service.RatePlansApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RatePlansApiFacade implements RatePlansApiDelegate {

    RatePlansApplicationService ratePlansApplicationService;

    @Override
    public ResponseEntity<RatePlanResponse> createRatePlan(CreateRatePlanRequest createRatePlanRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ratePlansApplicationService.createRatePlan(createRatePlanRequest));
    }

    @Override
    public ResponseEntity<RatePlanResponse> getRatePlan(UUID ratePlanId) {
        return ResponseEntity.ok(ratePlansApplicationService.getRatePlan(ratePlanId));
    }

    @Override
    public ResponseEntity<List<RatePlanResponse>> listRatePlans(UUID roomTypeId, Boolean refundable) {
        return ResponseEntity.ok(ratePlansApplicationService.listRatePlans(roomTypeId, refundable));
    }

    @Override
    public ResponseEntity<RatePlanResponse> updateRatePlan(
            UUID ratePlanId, UpdateRatePlanRequest updateRatePlanRequest) {
        return ResponseEntity.ok(
                ratePlansApplicationService.updateRatePlan(ratePlanId, updateRatePlanRequest)
        );
    }

    @Override
    public ResponseEntity<Void> deleteRatePlan(UUID ratePlanId) {
        ratePlansApplicationService.deleteRatePlan(ratePlanId);
        return ResponseEntity.noContent().build();
    }
}
