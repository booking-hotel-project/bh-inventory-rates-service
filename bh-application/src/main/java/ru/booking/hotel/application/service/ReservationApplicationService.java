package ru.booking.hotel.application.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.error.ValidationException;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.inventory.InventoryReservation;
import ru.booking.hotel.domain.inventory.InventoryReservationRepository;
import ru.booking.hotel.domain.inventory.ReservationStatus;
import ru.booking.hotel.domain.inventory.exception.ReservationErrorReason;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.exception.RoomErrorReason;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ReservationApplicationService {

    InventoryReservationRepository reservationRepository;
    InventoryDayRepository inventoryDayRepository;
    RoomRepository roomRepository;

    @Transactional
    public ReservationResult reserve(
            UUID bookingId,
            UUID roomTypeId,
            LocalDate checkIn,
            LocalDate checkOut,
            Integer quantity) {
        int nights = validate(bookingId, roomTypeId, checkIn, checkOut, quantity);

        Optional<InventoryReservation> existing = reservationRepository.findByBookingId(bookingId);
        if (existing.isPresent()) {
            InventoryReservation reservation = existing.get();
            if (reservation.getStatus() == ReservationStatus.RESERVED) {
                log.info("Повторное событие резерва для bookingId={}, пропущено", bookingId);
                return new ReservationResult(reservation, true);
            }
            throw new BusinessException(ReservationErrorReason.BookingAlreadyReleasedErrorReason.builder()
                    .bookingId(bookingId)
                    .build());
        }

        roomRepository.findById(roomTypeId)
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(roomTypeId)
                                .build()
                ));

        int updatedDays = inventoryDayRepository.reserve(roomTypeId, checkIn, checkOut, quantity);
        if (updatedDays != nights) {
            throw new BusinessException(ReservationErrorReason.InsufficientInventoryErrorReason.builder()
                    .bookingId(bookingId)
                    .roomTypeId(roomTypeId)
                    .checkIn(checkIn)
                    .checkOut(checkOut)
                    .quantity(quantity)
                    .build());
        }

        OffsetDateTime now = OffsetDateTime.now();
        InventoryReservation reservation = InventoryReservation.builder()
                .bookingId(bookingId)
                .roomTypeId(roomTypeId)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .quantity(quantity)
                .status(ReservationStatus.RESERVED)
                .createdAt(now)
                .updatedAt(now)
                .build();

        reservationRepository.save(reservation);

        log.info(
                "Номер зарезервирован: bookingId={}, reservationId={}, roomTypeId={}, nights={}, quantity={}",
                bookingId,
                reservation.getId(),
                roomTypeId,
                nights,
                quantity
        );

        return new ReservationResult(reservation, false);
    }

    @Audit(
            eventType = "INVENTORY_RESERVATION_RESCHEDULED",
            targetId = "#bookingId",
            details = {
                    @AuditDetail(key = "roomTypeId", value = "#roomTypeId"),
                    @AuditDetail(key = "checkIn", value = "#checkIn"),
                    @AuditDetail(key = "checkOut", value = "#checkOut")
            }
    )
    @Transactional
    public InventoryReservation reschedule(
            UUID bookingId,
            UUID roomTypeId,
            LocalDate checkIn,
            LocalDate checkOut,
            Integer quantity) {
        int nights = validate(bookingId, roomTypeId, checkIn, checkOut, quantity);

        InventoryReservation reservation = reservationRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new NotFoundException(
                        CommonErrorReason.InvalidRequestErrorReason.builder()
                                .message("Резерв для брони " + bookingId + " не найден")
                                .build()
                ));

        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new BusinessException(ReservationErrorReason.BookingAlreadyReleasedErrorReason.builder()
                    .bookingId(bookingId)
                    .build());
        }

        roomRepository.findById(roomTypeId)
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(roomTypeId)
                                .build()
                ));

        UUID oldRoomTypeId = reservation.getRoomTypeId();
        LocalDate oldCheckIn = reservation.getCheckIn();
        LocalDate oldCheckOut = reservation.getCheckOut();
        int oldQuantity = reservation.getQuantity();

        inventoryDayRepository.release(oldRoomTypeId, oldCheckIn, oldCheckOut, oldQuantity);

        int updatedDays = inventoryDayRepository.reserve(roomTypeId, checkIn, checkOut, quantity);
        if (updatedDays != nights) {
            inventoryDayRepository.reserve(oldRoomTypeId, oldCheckIn, oldCheckOut, oldQuantity);
            throw new BusinessException(ReservationErrorReason.InsufficientInventoryErrorReason.builder()
                    .bookingId(bookingId)
                    .roomTypeId(roomTypeId)
                    .checkIn(checkIn)
                    .checkOut(checkOut)
                    .quantity(quantity)
                    .build());
        }

        reservation.setRoomTypeId(roomTypeId);
        reservation.setCheckIn(checkIn);
        reservation.setCheckOut(checkOut);
        reservation.setQuantity(quantity);
        reservation.setUpdatedAt(OffsetDateTime.now());
        reservationRepository.update(reservation);

        log.info("Резерв перенесён: bookingId={}, roomTypeId={}, {} - {}",
                bookingId, roomTypeId, checkIn, checkOut);
        return reservation;
    }

    @Transactional
    public boolean release(UUID bookingId) {
        if (bookingId == null) {
            log.warn("Событие освобождения без bookingId проигнорировано");
            return false;
        }

        Optional<InventoryReservation> existing = reservationRepository.findByBookingId(bookingId);
        if (existing.isEmpty()) {
            log.warn("Событие освобождения для bookingId={}: резерв не найден", bookingId);
            return false;
        }

        InventoryReservation reservation = existing.get();
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            log.info("Повторное событие освобождения для bookingId={}, пропущено", bookingId);
            return false;
        }

        inventoryDayRepository.release(
                reservation.getRoomTypeId(),
                reservation.getCheckIn(),
                reservation.getCheckOut(),
                reservation.getQuantity()
        );

        reservation.setStatus(ReservationStatus.RELEASED);
        reservation.setUpdatedAt(OffsetDateTime.now());
        reservationRepository.update(reservation);

        log.info("Резерв освобождён: bookingId={}, reservationId={}", bookingId, reservation.getId());

        return true;
    }

    private int validate(
            UUID bookingId,
            UUID roomTypeId,
            LocalDate checkIn,
            LocalDate checkOut,
            Integer quantity) {
        if (bookingId == null) {
            throw validation("bookingId обязателен");
        }
        if (roomTypeId == null) {
            throw validation("roomTypeId обязателен");
        }
        if (checkIn == null || checkOut == null) {
            throw validation("Даты заезда и выезда обязательны");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw validation("Дата выезда должна быть позже даты заезда");
        }
        if (quantity == null || quantity < 1) {
            throw validation("Количество номеров должно быть не меньше 1");
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > 365) {
            throw validation("Период резерва не может превышать 365 ночей");
        }
        return (int) nights;
    }

    private ValidationException validation(String message) {
        return new ValidationException(CommonErrorReason.InvalidRequestErrorReason.builder()
                .message(message)
                .build());
    }

    public record ReservationResult(InventoryReservation reservation, boolean duplicate) {
    }
}
