package ru.booking.hotel.domain.room.exception;

import java.util.UUID;

import ru.booking.hotel.domain.error.AbstractErrorReason;
import ru.booking.hotel.domain.error.ErrorReason;

import lombok.Builder;

public abstract class RoomUnitErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class RoomUnitNotFoundErrorReason extends RoomUnitErrorReason {
        public UUID id;
        {
            template("Физический номер с идентификатором: ${id}, не найден");
        }
    }

    @Builder
    public final static class RoomNumberAlreadyExistsErrorReason extends RoomUnitErrorReason {
        public Integer roomNumber;
        {
            template("Номер комнаты: ${roomNumber}, уже существует");
        }
    }
}
