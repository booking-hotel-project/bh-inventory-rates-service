package ru.booking.hotel.domain.inventory.exception;

import java.time.LocalDate;
import java.util.UUID;

import ru.booking.hotel.domain.error.AbstractErrorReason;
import ru.booking.hotel.domain.error.ErrorReason;

import lombok.Builder;

public abstract class ReservationErrorReason extends AbstractErrorReason implements ErrorReason {

    @Builder
    public final static class InsufficientInventoryErrorReason extends ReservationErrorReason {
        public UUID bookingId;
        public UUID roomTypeId;
        public LocalDate checkIn;
        public LocalDate checkOut;
        public Integer quantity;
        {
            template("Недостаточно номеров для брони ${bookingId}: roomTypeId=${roomTypeId}, "
                    + "даты ${checkIn} - ${checkOut}, количество ${quantity}");
        }
    }

    @Builder
    public final static class BookingAlreadyReleasedErrorReason extends ReservationErrorReason {
        public UUID bookingId;
        {
            template("Бронирование ${bookingId} уже было освобождено, повторный резерв невозможен");
        }
    }
}
