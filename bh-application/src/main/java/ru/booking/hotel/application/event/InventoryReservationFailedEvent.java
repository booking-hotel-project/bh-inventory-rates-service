package ru.booking.hotel.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryReservationFailedEvent(
        UUID eventId,
        UUID bookingId,
        UUID roomTypeId,
        String reasonCode,
        String message,
        OffsetDateTime occurredAt
) {
}
