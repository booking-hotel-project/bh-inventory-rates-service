package ru.booking.hotel.application.kafka;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.booking.hotel.application.event.InventoryReleaseRequestedEvent;
import ru.booking.hotel.application.event.InventoryReservationFailedEvent;
import ru.booking.hotel.application.event.InventoryReserveRequestedEvent;
import ru.booking.hotel.application.event.InventoryReservedEvent;
import ru.booking.hotel.application.event.RoomOutOfServiceEvent;
import ru.booking.hotel.application.event.RoomStatusChangedEvent;
import ru.booking.hotel.application.service.ReservationApplicationService;
import ru.booking.hotel.application.service.RoomUnitsApplicationService;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.room.RoomStatus;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InventoryEventListener {

    final ObjectMapper objectMapper;
    final ReservationApplicationService reservationApplicationService;
    final RoomUnitsApplicationService roomUnitsApplicationService;
    final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topics.inventory-reserved}")
    String inventoryReservedTopic;

    @Value("${app.kafka.topics.inventory-reservation-failed}")
    String inventoryReservationFailedTopic;

    @KafkaListener(
            topics = "${app.kafka.topics.inventory-reserve-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onReserveRequested(String payload) {
        InventoryReserveRequestedEvent event = readEvent(payload, InventoryReserveRequestedEvent.class);
        if (event == null) {
            return;
        }

        try {
            ReservationApplicationService.ReservationResult result =
                    reservationApplicationService.reserve(
                            event.bookingId(),
                            event.roomTypeId(),
                            event.checkIn(),
                            event.checkOut(),
                            event.quantity()
                    );

            if (result.duplicate()) {
                log.info("Повторный reserve_requested для bookingId={} проигнорирован", event.bookingId());
                return;
            }

            publish(
                    inventoryReservedTopic,
                    key(event.bookingId()),
                    new InventoryReservedEvent(
                            UUID.randomUUID(),
                            event.bookingId(),
                            result.reservation().getId(),
                            result.reservation().getRoomTypeId(),
                            result.reservation().getCheckIn(),
                            result.reservation().getCheckOut(),
                            result.reservation().getQuantity(),
                            OffsetDateTime.now()
                    )
            );
        } catch (BusinessException ex) {
            log.warn("Резерв отклонён для bookingId={}: {}", event.bookingId(), ex.getMessage());
            publish(
                    inventoryReservationFailedTopic,
                    key(event.bookingId()),
                    new InventoryReservationFailedEvent(
                            UUID.randomUUID(),
                            event.bookingId(),
                            event.roomTypeId(),
                            ex.getReason().getCode(),
                            ex.getMessage(),
                            OffsetDateTime.now()
                    )
            );
        } catch (Exception ex) {
            log.error("Ошибка обработки reserve_requested для bookingId={}", event.bookingId(), ex);
            throw ex;
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.inventory-release-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onReleaseRequested(String payload) {
        InventoryReleaseRequestedEvent event = readEvent(payload, InventoryReleaseRequestedEvent.class);
        if (event == null) {
            return;
        }
        if (event.bookingId() == null) {
            log.warn("Событие release_requested без bookingId проигнорировано");
            return;
        }

        try {
            boolean released = reservationApplicationService.release(event.bookingId());
            log.info(
                    "Обработано release_requested для bookingId={}: released={}, reason={}",
                    event.bookingId(),
                    released,
                    event.reason()
            );
        } catch (Exception ex) {
            log.error("Ошибка обработки release_requested для bookingId={}", event.bookingId(), ex);
            throw ex;
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.room-status-changed}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onRoomStatusChanged(String payload) {
        RoomStatusChangedEvent event = readEvent(payload, RoomStatusChangedEvent.class);
        if (event == null) {
            return;
        }
        if (event.roomUnitId() == null || event.status() == null) {
            log.warn("Событие room.status_changed без roomUnitId/status проигнорировано");
            return;
        }

        try {
            RoomStatus status = RoomStatus.valueOf(event.status());
            roomUnitsApplicationService.applyStatusChange(event.roomUnitId(), status);
        } catch (IllegalArgumentException ex) {
            log.error(
                    "Некорректный статус в room.status_changed: roomUnitId={}, status={}",
                    event.roomUnitId(),
                    event.status()
            );
        } catch (BusinessException ex) {
            log.warn("Не удалось применить room.status_changed: {}", ex.getMessage());
        } catch (Exception ex) {
            log.error("Ошибка обработки room.status_changed для roomUnitId={}", event.roomUnitId(), ex);
            throw ex;
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.room-out-of-service}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onRoomOutOfService(String payload) {
        RoomOutOfServiceEvent event = readEvent(payload, RoomOutOfServiceEvent.class);
        if (event == null) {
            return;
        }
        if (event.roomUnitId() == null) {
            log.warn("Событие room.out_of_service без roomUnitId проигнорировано");
            return;
        }

        try {
            roomUnitsApplicationService.applyStatusChange(
                    event.roomUnitId(), RoomStatus.OUT_OF_SERVICE);
        } catch (BusinessException ex) {
            log.warn("Не удалось применить room.out_of_service: {}", ex.getMessage());
        } catch (Exception ex) {
            log.error("Ошибка обработки room.out_of_service для roomUnitId={}", event.roomUnitId(), ex);
            throw ex;
        }
    }

    private String key(UUID id) {
        return id == null ? "unknown" : id.toString();
    }

    private <T> T readEvent(String payload, Class<T> eventType) {
        try {
            return objectMapper.readValue(payload, eventType);
        } catch (Exception ex) {
            log.error("Не удалось прочитать событие {}: {}", eventType.getSimpleName(), payload, ex);
            return null;
        }
    }

    private void publish(String topic, String key, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, key, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Не удалось отправить событие в {}: {}", topic, payload, ex);
                        } else {
                            log.info("Событие отправлено в {}: {}", topic, payload);
                        }
                    });
        } catch (Exception ex) {
            log.error("Не удалось сериализовать событие для {}: {}", topic, event, ex);
        }
    }
}
