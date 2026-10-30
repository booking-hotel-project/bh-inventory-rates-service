package ru.booking.hotel.domain.inventory;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.*;
import lombok.experimental.FieldDefaults;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InventoryReservation implements Serializable {

    private static final long serialVersionUID = 1L;

    UUID id;
    UUID bookingId;
    UUID roomTypeId;
    LocalDate checkIn;
    LocalDate checkOut;
    Integer quantity;
    ReservationStatus status;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;

}
