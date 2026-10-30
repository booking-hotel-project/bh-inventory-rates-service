package ru.booking.hotel.application.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.InventoryApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.InventoryDayResponse;
import ru.booking.hotel.application.api.inventoryrates.model.ReplaceInventoryRequest;
import ru.booking.hotel.application.service.InventoryApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryApiFacade implements InventoryApiDelegate {

    InventoryApplicationService inventoryApplicationService;

    @Override
    public ResponseEntity<List<InventoryDayResponse>> getInventoryDays(
            UUID roomTypeId, LocalDate from, LocalDate to) {
        return ResponseEntity.ok(
                inventoryApplicationService.getInventoryDays(roomTypeId, from, to)
        );
    }

    @Override
    public ResponseEntity<List<InventoryDayResponse>> replaceInventoryDays(
            ReplaceInventoryRequest replaceInventoryRequest) {
        return ResponseEntity.ok(
                inventoryApplicationService.replaceInventoryDays(replaceInventoryRequest)
        );
    }
}
