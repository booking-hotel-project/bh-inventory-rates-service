package ru.booking.hotel.domain.room.exception;

import java.util.UUID;

import ru.booking.hotel.domain.error.AbstractErrorReason;
import ru.booking.hotel.domain.error.ErrorReason;

import lombok.Builder;

public abstract class RoomErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class RoomTypeNotFoundErrorReason extends RoomErrorReason {
        public UUID id;
        {
            template("Тип номера с идентификатором: ${id}, не найден");
        }
    }

    @Builder
    public final static class RoomTypeAlreadyExistsErrorReason extends RoomErrorReason {
        public String name;
        {
            template("Тип номера с названием: ${name}, уже существует");
        }
    }

    @Builder
    public final static class RoomTypeInUseErrorReason extends RoomErrorReason {
        public UUID id;
        {
            template("Тип номера с идентификатором: ${id}, используется физическими номерами или тарифами");
        }
    }
}
