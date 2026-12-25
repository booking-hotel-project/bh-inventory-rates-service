package ru.booking.hotel.application.api;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.booking.hotel.application.service.ReservationApplicationService;
import ru.booking.hotel.domain.rate.RatePlanCancellationPolicy;
import ru.booking.hotel.domain.rate.RatePlanRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/v1/inventory/internal")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InternalInventoryController {

    RatePlanRepository ratePlanRepository;
    ReservationApplicationService reservationApplicationService;

    @GetMapping("/rate-plans/{ratePlanId}/cancellation-policy")
    public ResponseEntity<RatePlanCancellationPolicy> getCancellationPolicy(
            @PathVariable("ratePlanId") UUID ratePlanId) {
        return ratePlanRepository.findCancellationPolicy(ratePlanId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/reservations/{bookingId}/reschedule")
    public ResponseEntity<Void> reschedule(
            @PathVariable("bookingId") UUID bookingId,
            @RequestBody RescheduleReservationRequest request) {
        reservationApplicationService.reschedule(
                bookingId,
                request.roomTypeId(),
                request.checkIn(),
                request.checkOut(),
                request.quantity() == null ? 1 : request.quantity()
        );
        return ResponseEntity.noContent().build();
    }

    public record RescheduleReservationRequest(
            UUID roomTypeId,
            LocalDate checkIn,
            LocalDate checkOut,
            Integer quantity
    ) {
    }
}
