package ru.booking.hotel.domain.room;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level= AccessLevel.PRIVATE)
public class RoomType {

    UUID id;
    String name;
    Integer capacity;
    JsonNode amenities;

}
