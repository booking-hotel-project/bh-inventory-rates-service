package ru.booking.hotel.application.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.RoomUnitsApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRoomUnitRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RoomUnitResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomUnitRequest;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomUnitStatusRequest;
import ru.booking.hotel.application.service.RoomUnitsApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomUnitsApiFacade implements RoomUnitsApiDelegate {

    RoomUnitsApplicationService roomUnitsApplicationService;

    @Override
    public ResponseEntity<RoomUnitResponse> createRoomUnit(CreateRoomUnitRequest createRoomUnitRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomUnitsApplicationService.createRoomUnit(createRoomUnitRequest));
    }

    @Override
    public ResponseEntity<RoomUnitResponse> getRoomUnit(UUID roomUnitId) {
        return ResponseEntity.ok(roomUnitsApplicationService.getRoomUnit(roomUnitId));
    }

    @Override
    public ResponseEntity<List<RoomUnitResponse>> listRoomUnits(UUID roomTypeId, String status) {
        return ResponseEntity.ok(roomUnitsApplicationService.listRoomUnits(roomTypeId, status));
    }

    @Override
    public ResponseEntity<RoomUnitResponse> updateRoomUnit(
            UUID roomUnitId, UpdateRoomUnitRequest updateRoomUnitRequest) {
        return ResponseEntity.ok(
                roomUnitsApplicationService.updateRoomUnit(roomUnitId, updateRoomUnitRequest)
        );
    }

    @Override
    public ResponseEntity<RoomUnitResponse> updateRoomUnitStatus(
            UUID roomUnitId, UpdateRoomUnitStatusRequest updateRoomUnitStatusRequest) {
        return ResponseEntity.ok(
                roomUnitsApplicationService.updateRoomUnitStatus(
                        roomUnitId, updateRoomUnitStatusRequest)
        );
    }

    @Override
    public ResponseEntity<Void> deleteRoomUnit(UUID roomUnitId) {
        roomUnitsApplicationService.deleteRoomUnit(roomUnitId);
        return ResponseEntity.noContent().build();
    }
}
