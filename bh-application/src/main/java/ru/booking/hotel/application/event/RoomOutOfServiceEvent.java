package ru.booking.hotel.application.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RoomOutOfServiceEvent(
        UUID eventId,
        UUID roomUnitId,
        String reason,
        OffsetDateTime occurredAt
) {
}
