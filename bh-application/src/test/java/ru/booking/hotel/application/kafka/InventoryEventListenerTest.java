package ru.booking.hotel.application.kafka;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import ru.booking.hotel.application.event.InventoryReserveRequestedEvent;
import ru.booking.hotel.application.event.RoomStatusChangedEvent;
import ru.booking.hotel.application.service.ReservationApplicationService;
import ru.booking.hotel.application.service.RoomUnitsApplicationService;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.inventory.InventoryReservation;
import ru.booking.hotel.domain.inventory.ReservationStatus;
import ru.booking.hotel.domain.inventory.exception.ReservationErrorReason;
import ru.booking.hotel.domain.room.RoomStatus;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryEventListenerTest {

    private static final UUID EVENT_ID = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    private static final UUID BOOKING_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID ROOM_TYPE_ID = UUID.fromString("770e8400-e29b-41d4-a716-446655440001");
    private static final UUID ROOM_UNIT_ID = UUID.fromString("770e8400-e29b-41d4-a716-446655440101");
    private static final LocalDate CHECK_IN = LocalDate.of(2027, 1, 10);
    private static final LocalDate CHECK_OUT = LocalDate.of(2027, 1, 12);

    @Mock
    ReservationApplicationService reservationApplicationService;

    @Mock
    RoomUnitsApplicationService roomUnitsApplicationService;

    @Mock
    KafkaTemplate<String, String> kafkaTemplate;

    ObjectMapper objectMapper;
    InventoryEventListener listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        listener = new InventoryEventListener(
                objectMapper,
                reservationApplicationService,
                roomUnitsApplicationService,
                kafkaTemplate
        );
        ReflectionTestUtils.setField(listener, "inventoryReservedTopic", "inventory.reserved");
        ReflectionTestUtils.setField(
                listener, "inventoryReservationFailedTopic", "inventory.reservation_failed");

        CompletableFuture<SendResult<String, String>> future = CompletableFuture.completedFuture(null);
        lenient().when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(future);
    }

    @Test
    void reserveRequestedPublishesReservedEvent() throws Exception {
        InventoryReservation reservation = InventoryReservation.builder()
                .id(UUID.randomUUID())
                .bookingId(BOOKING_ID)
                .roomTypeId(ROOM_TYPE_ID)
                .checkIn(CHECK_IN)
                .checkOut(CHECK_OUT)
                .quantity(1)
                .status(ReservationStatus.RESERVED)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        when(reservationApplicationService.reserve(BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1))
                .thenReturn(new ReservationApplicationService.ReservationResult(reservation, false));

        listener.onReserveRequested(objectMapper.writeValueAsString(new InventoryReserveRequestedEvent(
                EVENT_ID, BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 1, OffsetDateTime.now())));

        verify(kafkaTemplate).send(eq("inventory.reserved"), eq(BOOKING_ID.toString()), anyString());
    }

    @Test
    void reserveRequestedPublishesFailureWhenInventoryIsInsufficient() throws Exception {
        when(reservationApplicationService.reserve(BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 99))
                .thenThrow(new BusinessException(
                        ReservationErrorReason.InsufficientInventoryErrorReason.builder()
                                .bookingId(BOOKING_ID)
                                .roomTypeId(ROOM_TYPE_ID)
                                .checkIn(CHECK_IN)
                                .checkOut(CHECK_OUT)
                                .quantity(99)
                                .build()));

        listener.onReserveRequested(objectMapper.writeValueAsString(new InventoryReserveRequestedEvent(
                EVENT_ID, BOOKING_ID, ROOM_TYPE_ID, CHECK_IN, CHECK_OUT, 99, OffsetDateTime.now())));

        verify(kafkaTemplate).send(
                eq("inventory.reservation_failed"), eq(BOOKING_ID.toString()), anyString());
    }

    @Test
    void roomStatusChangedAppliesStatus() throws Exception {
        listener.onRoomStatusChanged(objectMapper.writeValueAsString(new RoomStatusChangedEvent(
                EVENT_ID, ROOM_UNIT_ID, "MAINTENANCE", OffsetDateTime.now())));

        verify(roomUnitsApplicationService).applyStatusChange(ROOM_UNIT_ID, RoomStatus.MAINTENANCE);
    }

    @Test
    void roomOutOfServiceAppliesOutOfServiceStatus() throws Exception {
        listener.onRoomOutOfService("""
                {"eventId":"aaaaaaaa-1111-4111-8111-111111111111",
                 "roomUnitId":"770e8400-e29b-41d4-a716-446655440101",
                 "reason":"BROKEN_LOCK",
                 "occurredAt":"2026-10-26T11:22:00Z"}
                """);

        verify(roomUnitsApplicationService).applyStatusChange(ROOM_UNIT_ID, RoomStatus.OUT_OF_SERVICE);
    }
}
