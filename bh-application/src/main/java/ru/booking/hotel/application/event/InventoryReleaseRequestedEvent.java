package ru.booking.hotel.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryReleaseRequestedEvent(
        UUID eventId,
        UUID bookingId,
        String reason,
        OffsetDateTime occurredAt
) {
}
