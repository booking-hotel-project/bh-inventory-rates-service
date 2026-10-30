package ru.booking.hotel.application.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.AvailabilityApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.AvailabilityResponse;
import ru.booking.hotel.application.service.AvailabilityApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AvailabilityApiFacade implements AvailabilityApiDelegate {

    AvailabilityApplicationService availabilityApplicationService;

    @Override
    public ResponseEntity<List<AvailabilityResponse>> searchAvailability(
            LocalDate checkIn,
            LocalDate checkOut,
            Integer guests,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            List<String> amenities,
            UUID roomTypeId,
            Boolean refundable) {
        return ResponseEntity.ok(
                availabilityApplicationService.searchAvailability(
                        checkIn,
                        checkOut,
                        guests,
                        minPrice,
                        maxPrice,
                        amenities,
                        roomTypeId,
                        refundable
                )
        );
    }
}
