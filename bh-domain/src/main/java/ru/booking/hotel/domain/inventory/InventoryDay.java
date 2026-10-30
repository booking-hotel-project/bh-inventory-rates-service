package ru.booking.hotel.domain.inventory;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

import lombok.*;
import lombok.experimental.FieldDefaults;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(of = {"roomTypeId", "date"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InventoryDay implements Serializable {

    private static final long serialVersionUID = 1L;

    UUID roomTypeId;
    LocalDate date;
    Integer totalRooms;
    Integer availableRooms;

}
