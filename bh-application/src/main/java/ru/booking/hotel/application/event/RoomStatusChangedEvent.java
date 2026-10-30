package ru.booking.hotel.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RoomStatusChangedEvent(
        UUID eventId,
        UUID roomUnitId,
        String status,
        OffsetDateTime occurredAt
) {
}
