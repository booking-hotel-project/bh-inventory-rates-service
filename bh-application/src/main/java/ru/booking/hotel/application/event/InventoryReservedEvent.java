package ru.booking.hotel.application.event;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryReservedEvent(
        UUID eventId,
        UUID bookingId,
        UUID reservationId,
        UUID roomTypeId,
        LocalDate checkIn,
        LocalDate checkOut,
        Integer quantity,
        OffsetDateTime occurredAt
) {
}
