package ru.booking.hotel.application.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import ru.booking.hotel.application.api.inventoryrates.api.PricesApiDelegate;
import ru.booking.hotel.application.api.inventoryrates.model.PriceDayResponse;
import ru.booking.hotel.application.api.inventoryrates.model.ReplacePriceDaysRequest;
import ru.booking.hotel.application.service.PricesApplicationService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PricesApiFacade implements PricesApiDelegate {

    PricesApplicationService pricesApplicationService;

    @Override
    public ResponseEntity<List<PriceDayResponse>> getRatePlanPrices(
            UUID ratePlanId, LocalDate from, LocalDate to) {
        return ResponseEntity.ok(
                pricesApplicationService.getRatePlanPrices(ratePlanId, from, to)
        );
    }

    @Override
    public ResponseEntity<List<PriceDayResponse>> replaceRatePlanPrices(
            UUID ratePlanId, ReplacePriceDaysRequest replacePriceDaysRequest) {
        return ResponseEntity.ok(
                pricesApplicationService.replaceRatePlanPrices(
                        ratePlanId, replacePriceDaysRequest)
        );
    }
}
