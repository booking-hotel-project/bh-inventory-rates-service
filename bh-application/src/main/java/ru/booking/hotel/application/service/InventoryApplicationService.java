package ru.booking.hotel.application.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.application.api.inventoryrates.model.InventoryDayItem;
import ru.booking.hotel.application.api.inventoryrates.model.InventoryDayResponse;
import ru.booking.hotel.application.api.inventoryrates.model.ReplaceInventoryRequest;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.error.ValidationException;
import ru.booking.hotel.domain.inventory.InventoryDay;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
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
public class InventoryApplicationService {

    InventoryDayRepository inventoryDayRepository;
    RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public List<InventoryDayResponse> getInventoryDays(
            UUID roomTypeId, LocalDate from, LocalDate to) {
        log.info("Получен запрос на получение остатков: roomTypeId={}, from={}, to={}", roomTypeId, from, to);

        checkRoomTypeExists(roomTypeId);
        checkDateRange(from, to);

        return inventoryDayRepository.findByRoomTypeIdAndDateRange(roomTypeId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    @Audit(eventType = "INVENTORY_DAYS_REPLACED", targetId = "#replaceInventoryRequest.roomTypeId")
    @Transactional
    public List<InventoryDayResponse> replaceInventoryDays(
            ReplaceInventoryRequest replaceInventoryRequest) {
        UUID roomTypeId = replaceInventoryRequest.getRoomTypeId();
        log.info("Получен запрос на изменение остатков: roomTypeId={}", roomTypeId);

        checkRoomTypeExists(roomTypeId);

        List<InventoryDayItem> items = replaceInventoryRequest.getDays();
        if (items == null || items.isEmpty()) {
            throw validation("Список остатков не может быть пустым");
        }

        Set<LocalDate> dates = new HashSet<>();
        for (InventoryDayItem item : items) {
            if (item.getDate() == null) {
                throw validation("Дата остатка не может быть пустой");
            }
            if (!dates.add(item.getDate())) {
                throw validation("Дата " + item.getDate() + " указана более одного раза");
            }
            if (item.getTotalRooms() == null || item.getTotalRooms() < 0) {
                throw validation("Количество всего номеров на " + item.getDate() + " не может быть отрицательным");
            }
            if (item.getAvailableRooms() == null || item.getAvailableRooms() < 0) {
                throw validation("Количество доступных номеров на " + item.getDate() + " не может быть отрицательным");
            }
            if (item.getAvailableRooms() > item.getTotalRooms()) {
                throw validation(
                        "Доступных номеров на " + item.getDate()
                                + " не может быть больше общего количества"
                );
            }
        }

        List<InventoryDay> days = items.stream()
                .map(item -> {
                    InventoryDay inventoryDay = new InventoryDay();
                    inventoryDay.setRoomTypeId(roomTypeId);
                    inventoryDay.setDate(item.getDate());
                    inventoryDay.setTotalRooms(item.getTotalRooms());
                    inventoryDay.setAvailableRooms(item.getAvailableRooms());
                    return inventoryDay;
                })
                .toList();

        inventoryDayRepository.saveAll(roomTypeId, days);

        LocalDate from = items.stream().map(InventoryDayItem::getDate).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate to = items.stream().map(InventoryDayItem::getDate).max(Comparator.naturalOrder()).orElseThrow();

        log.info("Остатки сохранены: roomTypeId={}, days={}", roomTypeId, days.size());

        return inventoryDayRepository.findByRoomTypeIdAndDateRange(roomTypeId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    private void checkRoomTypeExists(UUID roomTypeId) {
        roomRepository.findById(roomTypeId)
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(roomTypeId)
                                .build()
                ));
    }

    private void checkDateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw validation("Период должен содержать даты from и to");
        }
        if (from.isAfter(to)) {
            throw validation("Дата from не может быть позже даты to");
        }
    }

    private ValidationException validation(String message) {
        return new ValidationException(CommonErrorReason.InvalidRequestErrorReason.builder()
                .message(message)
                .build());
    }

    private InventoryDayResponse toResponse(InventoryDay inventoryDay) {
        return new InventoryDayResponse()
                .roomTypeId(inventoryDay.getRoomTypeId())
                .date(inventoryDay.getDate())
                .totalRooms(inventoryDay.getTotalRooms())
                .availableRooms(inventoryDay.getAvailableRooms());
    }
}
