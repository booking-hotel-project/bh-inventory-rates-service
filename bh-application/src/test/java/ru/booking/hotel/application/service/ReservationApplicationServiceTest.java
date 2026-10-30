package ru.booking.hotel.application.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.inventory.InventoryReservation;
import ru.booking.hotel.domain.inventory.InventoryReservationRepository;
import ru.booking.hotel.domain.inventory.ReservationStatus;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationApplicationServiceTest {

    private static final UUID BOOKING_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID ROOM_TYPE_ID = UUID.fromString("770e8400-e29b-41d4-a716-446655440001");
    private static final LocalDate CHECK_IN = LocalDate.of(2027, 1, 10);
    private static final LocalDate CHECK_OUT = LocalDate.of(2027, 1, 12);

    @Mock
    InventoryReservationRepository reservationRepository;

    @Mock
    InventoryDayRepository inventoryDayRepository;

    @Mock
    RoomRepository roomRepository;

    @InjectMocks
    ReservationApplicationService service;

    @Test
    void reserveCreatesReservationAndDecrementsInventory() {
        when(reservationRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.empty());
        when(roomRepository.findById(ROOM_TYPE_ID))
                .thenReturn(Optional.of(new RoomType(ROOM_TYPE_ID, "Стандарт", 2, null)));
        when(inventoryDayRepository.reserve(ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1)).thenReturn(2);
        when(reservationRepository.save(any(InventoryReservation.class))).thenAnswer(invocation -> {
            InventoryReservation reservation = invocation.getArgument(0);
            reservation.setId(UUID.randomUUID());
            return reservation;
        });

        ReservationApplicationService.ReservationResult result = service.reserve(
                BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1);

        assertFalse(result.duplicate());
        assertEquals(ReservationStatus.RESERVED, result.reservation().getStatus());
        assertEquals(BOOKING_ID, result.reservation().getBookingId());
        verify(inventoryDayRepository).reserve(ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1);
        verify(reservationRepository).save(any(InventoryReservation.class));
    }

    @Test
    void reserveIsIdempotentForReservedBooking() {
        InventoryReservation existing = reservedReservation();
        when(reservationRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(existing));

        ReservationApplicationService.ReservationResult result = service.reserve(
                BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1);

        assertTrue(result.duplicate());
        verifyNoInteractions(inventoryDayRepository, roomRepository);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void reserveFailsWhenInventoryIsInsufficient() {
        when(reservationRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.empty());
        when(roomRepository.findById(ROOM_TYPE_ID))
                .thenReturn(Optional.of(new RoomType(ROOM_TYPE_ID, "Стандарт", 2, null)));
        when(inventoryDayRepository.reserve(ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1)).thenReturn(1);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.reserve(BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1)
        );

        assertEquals("InsufficientInventoryErrorReason", exception.getReason().getCode());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void releaseReturnsInventoryAndMarksReservationReleased() {
        InventoryReservation existing = reservedReservation();
        when(reservationRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(existing));
        when(reservationRepository.update(any(InventoryReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        boolean released = service.release(BOOKING_ID);

        assertTrue(released);
        assertEquals(ReservationStatus.RELEASED, existing.getStatus());
        verify(inventoryDayRepository).release(ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1);
        verify(reservationRepository).update(existing);
    }

    @Test
    void releaseIsIdempotentForReleasedBooking() {
        InventoryReservation existing = reservedReservation();
        existing.setStatus(ReservationStatus.RELEASED);
        when(reservationRepository.findByBookingId(BOOKING_ID)).thenReturn(Optional.of(existing));

        boolean released = service.release(BOOKING_ID);

        assertFalse(released);
        verifyNoInteractions(inventoryDayRepository);
        verify(reservationRepository, never()).update(any());
    }

    private InventoryReservation reservedReservation() {
        OffsetDateTime now = OffsetDateTime.now();
        return InventoryReservation.builder()
                .id(UUID.randomUUID())
                .bookingId(BOOKING_ID)
                .roomTypeId(ROOM_TYPE_ID)
                .checkIn(CHECK_IN)
                .checkOut(CHECK_OUT)
                .quantity(1)
                .status(ReservationStatus.RESERVED)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
