package ru.booking.hotel.application.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRoomUnitRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RoomUnitResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomUnitRequest;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomUnitStatusRequest;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.error.ValidationException;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomStatus;
import ru.booking.hotel.domain.room.RoomUnit;
import ru.booking.hotel.domain.room.RoomUnitRepository;
import ru.booking.hotel.domain.room.exception.RoomErrorReason;
import ru.booking.hotel.domain.room.exception.RoomUnitErrorReason;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomUnitsApplicationService {

    RoomUnitRepository roomUnitRepository;
    RoomRepository roomRepository;
    InventoryDayRepository inventoryDayRepository;

    @Audit(eventType = "ROOM_UNIT_CREATED", targetId = "#result.id")
    @Transactional
    public RoomUnitResponse createRoomUnit(CreateRoomUnitRequest createRoomUnitRequest) {
        log.info(
                "Получен запрос на создание физического номера: roomTypeId={}, roomNumber={}",
                createRoomUnitRequest.getRoomTypeId(),
                createRoomUnitRequest.getRoomNumber()
        );

        roomRepository.findById(createRoomUnitRequest.getRoomTypeId())
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(createRoomUnitRequest.getRoomTypeId())
                                .build()
                ));

        if (roomUnitRepository.existsByRoomNumber(createRoomUnitRequest.getRoomNumber())) {
            throw new BusinessException(RoomUnitErrorReason.RoomNumberAlreadyExistsErrorReason.builder()
                    .roomNumber(createRoomUnitRequest.getRoomNumber())
                    .build());
        }

        RoomStatus status = toStatus(createRoomUnitRequest.getStatus());

        RoomUnit roomUnit = new RoomUnit();
        roomUnit.setRoomTypeId(createRoomUnitRequest.getRoomTypeId());
        roomUnit.setRoomNumber(createRoomUnitRequest.getRoomNumber());
        roomUnit.setStatus(status);

        roomUnitRepository.save(roomUnit);

        inventoryDayRepository.adjustRoomUnits(
                roomUnit.getRoomTypeId(),
                1,
                status.isAvailableForBooking() ? 1 : 0,
                LocalDate.now()
        );

        log.info("Физический номер создан: id={}, roomNumber={}", roomUnit.getId(), roomUnit.getRoomNumber());

        return toResponse(roomUnit);
    }

    @Transactional(readOnly = true)
    public RoomUnitResponse getRoomUnit(UUID roomUnitId) {
        log.info("Получен запрос на получение физического номера: id={}", roomUnitId);

        return toResponse(findRoomUnit(roomUnitId));
    }

    @Transactional(readOnly = true)
    public List<RoomUnitResponse> listRoomUnits(UUID roomTypeId, String status) {
        log.info("Получен запрос на получение списка физических номеров: roomTypeId={}, status={}", roomTypeId, status);

        RoomStatus roomStatus = parseStatus(status);

        return roomUnitRepository.findAll(roomTypeId, roomStatus).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RoomUnitResponse updateRoomUnit(UUID roomUnitId, UpdateRoomUnitRequest updateRoomUnitRequest) {
        log.info("Получен запрос на обновление физического номера: id={}", roomUnitId);

        RoomUnit roomUnit = findRoomUnit(roomUnitId);

        if (roomUnitRepository.existsByRoomNumberAndIdNot(
                updateRoomUnitRequest.getRoomNumber(), roomUnitId)) {
            throw new BusinessException(RoomUnitErrorReason.RoomNumberAlreadyExistsErrorReason.builder()
                    .roomNumber(updateRoomUnitRequest.getRoomNumber())
                    .build());
        }

        RoomStatus oldStatus = roomUnit.getStatus();
        RoomStatus newStatus = updateRoomUnitRequest.getStatus() == null
                ? oldStatus
                : RoomStatus.valueOf(updateRoomUnitRequest.getStatus().getValue());

        roomUnit.setRoomNumber(updateRoomUnitRequest.getRoomNumber());
        roomUnit.setStatus(newStatus);

        RoomUnit updatedRoomUnit = roomUnitRepository.update(roomUnit);

        inventoryDayRepository.adjustRoomUnits(
                updatedRoomUnit.getRoomTypeId(),
                0,
                availabilityDelta(oldStatus, newStatus),
                LocalDate.now()
        );

        log.info("Физический номер обновлён: id={}, roomNumber={}", updatedRoomUnit.getId(), updatedRoomUnit.getRoomNumber());

        return toResponse(updatedRoomUnit);
    }

    @Audit(
            eventType = "ROOM_UNIT_STATUS_CHANGED",
            targetId = "#roomUnitId",
            details = {
                    @AuditDetail(key = "status", value = "#updateRoomUnitStatusRequest.status")
            }
    )
    @Transactional
    public RoomUnitResponse updateRoomUnitStatus(
            UUID roomUnitId, UpdateRoomUnitStatusRequest updateRoomUnitStatusRequest) {
        log.info("Получен запрос на изменение статуса физического номера: id={}", roomUnitId);

        RoomUnit roomUnit = findRoomUnit(roomUnitId);
        RoomStatus newStatus = RoomStatus.valueOf(updateRoomUnitStatusRequest.getStatus().getValue());

        return toResponse(changeStatus(roomUnit, newStatus));
    }

    @Audit(
            eventType = "ROOM_UNIT_STATUS_CHANGED",
            targetId = "#roomUnitId",
            details = {
                    @AuditDetail(key = "status", value = "#newStatus")
            }
    )
    @Transactional
    public void applyStatusChange(UUID roomUnitId, RoomStatus newStatus) {
        log.info(
                "Получено событие изменения статуса физического номера: id={}, status={}",
                roomUnitId,
                newStatus
        );

        RoomUnit roomUnit = findRoomUnit(roomUnitId);
        changeStatus(roomUnit, newStatus);
    }

    @Audit(eventType = "ROOM_UNIT_DELETED", targetId = "#roomUnitId")
    @Transactional
    public void deleteRoomUnit(UUID roomUnitId) {
        log.info("Получен запрос на удаление физического номера: id={}", roomUnitId);

        RoomUnit roomUnit = findRoomUnit(roomUnitId);

        inventoryDayRepository.adjustRoomUnits(
                roomUnit.getRoomTypeId(),
                -1,
                roomUnit.getStatus().isAvailableForBooking() ? -1 : 0,
                LocalDate.now()
        );

        roomUnitRepository.deleteById(roomUnitId);

        log.info("Физический номер удалён: id={}, roomNumber={}", roomUnitId, roomUnit.getRoomNumber());
    }

    private RoomUnit findRoomUnit(UUID roomUnitId) {
        return roomUnitRepository.findById(roomUnitId)
                .orElseThrow(() -> new NotFoundException(
                        RoomUnitErrorReason.RoomUnitNotFoundErrorReason.builder()
                                .id(roomUnitId)
                                .build()
                ));
    }

    private RoomUnit changeStatus(RoomUnit roomUnit, RoomStatus newStatus) {
        RoomStatus oldStatus = roomUnit.getStatus();
        if (oldStatus == newStatus) {
            return roomUnit;
        }

        roomUnit.setStatus(newStatus);
        RoomUnit updatedRoomUnit = roomUnitRepository.update(roomUnit);

        inventoryDayRepository.adjustRoomUnits(
                updatedRoomUnit.getRoomTypeId(),
                0,
                availabilityDelta(oldStatus, newStatus),
                LocalDate.now()
        );

        log.info(
                "Статус физического номера изменён: id={}, oldStatus={}, newStatus={}",
                updatedRoomUnit.getId(),
                oldStatus,
                newStatus
        );

        return updatedRoomUnit;
    }

    private RoomStatus toStatus(CreateRoomUnitRequest.StatusEnum status) {
        return status == null ? RoomStatus.OPEN : RoomStatus.valueOf(status.getValue());
    }

    private RoomStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return RoomStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(CommonErrorReason.InvalidRequestErrorReason.builder()
                    .message("Некорректный статус номера: " + status)
                    .build());
        }
    }

    private int availabilityDelta(RoomStatus oldStatus, RoomStatus newStatus) {
        return Boolean.compare(newStatus.isAvailableForBooking(), oldStatus.isAvailableForBooking());
    }

    private RoomUnitResponse toResponse(RoomUnit roomUnit) {
        return new RoomUnitResponse()
                .id(roomUnit.getId())
                .roomTypeId(roomUnit.getRoomTypeId())
                .roomNumber(roomUnit.getRoomNumber())
                .status(RoomUnitResponse.StatusEnum.fromValue(roomUnit.getStatus().name()));
    }
}
