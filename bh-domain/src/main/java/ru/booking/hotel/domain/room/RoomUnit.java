package ru.booking.hotel.domain.room;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RoomUnit {

    UUID id;
    UUID roomTypeId;
    Integer roomNumber;
    RoomStatus status;

}
