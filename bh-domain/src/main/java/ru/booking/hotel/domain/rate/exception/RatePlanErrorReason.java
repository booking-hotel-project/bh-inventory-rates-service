package ru.booking.hotel.domain.rate.exception;

import java.util.UUID;

import ru.booking.hotel.domain.error.AbstractErrorReason;
import ru.booking.hotel.domain.error.ErrorReason;

import lombok.Builder;

public abstract class RatePlanErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class RatePlanNotFoundErrorReason extends RatePlanErrorReason {
        public UUID id;
        {
            template("Тариф с идентификатором: ${id}, не найден");
        }
    }

    @Builder
    public final static class RatePlanAlreadyExistsErrorReason extends RatePlanErrorReason {
        public String name;
        {
            template("Тариф с названием: ${name}, уже существует для этого типа номера");
        }
    }
}
