package ru.booking.hotel.application.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.RoomTypesApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRoomTypeRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RoomTypeResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomTypeRequest;
import ru.booking.hotel.application.service.RoomTypesApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomTypesApiFacade implements RoomTypesApiDelegate {

    RoomTypesApplicationService roomTypesApplicationService;

    @Override
    public ResponseEntity<RoomTypeResponse> createRoomType(CreateRoomTypeRequest createRoomTypeRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomTypesApplicationService.createRoomType(createRoomTypeRequest));
    }

    @Override
    public ResponseEntity<RoomTypeResponse> getRoomType(UUID roomTypeId) {
        return ResponseEntity.ok(roomTypesApplicationService.getRoomType(roomTypeId));
    }

    @Override
    public ResponseEntity<List<RoomTypeResponse>> listRoomTypes(Integer capacity, List<String> amenities) {
        return ResponseEntity.ok(roomTypesApplicationService.listRoomTypes(capacity, amenities));
    }

    @Override
    public ResponseEntity<RoomTypeResponse> updateRoomType(
            UUID roomTypeId, UpdateRoomTypeRequest updateRoomTypeRequest) {
        return ResponseEntity.ok(
                roomTypesApplicationService.updateRoomType(roomTypeId, updateRoomTypeRequest)
        );
    }

    @Override
    public ResponseEntity<Void> deleteRoomType(UUID roomTypeId) {
        roomTypesApplicationService.deleteRoomType(roomTypeId);
        return ResponseEntity.noContent().build();
    }
}
