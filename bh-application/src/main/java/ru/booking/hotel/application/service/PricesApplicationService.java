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
import ru.booking.hotel.application.api.inventoryrates.model.PriceDayItem;
import ru.booking.hotel.application.api.inventoryrates.model.PriceDayResponse;
import ru.booking.hotel.application.api.inventoryrates.model.ReplacePriceDaysRequest;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.error.ValidationException;
import ru.booking.hotel.domain.rate.PriceDay;
import ru.booking.hotel.domain.rate.PriceDayRepository;
import ru.booking.hotel.domain.rate.RatePlanRepository;
import ru.booking.hotel.domain.rate.exception.RatePlanErrorReason;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PricesApplicationService {

    RatePlanRepository ratePlanRepository;
    PriceDayRepository priceDayRepository;

    @Transactional(readOnly = true)
    public List<PriceDayResponse> getRatePlanPrices(UUID ratePlanId, LocalDate from, LocalDate to) {
        log.info("Получен запрос на получение цен тарифа: id={}, from={}, to={}", ratePlanId, from, to);

        checkRatePlanExists(ratePlanId);
        checkDateRange(from, to);

        return priceDayRepository.findByRatePlanIdAndDateRange(ratePlanId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    @Audit(eventType = "RATE_PLAN_PRICES_REPLACED", targetId = "#ratePlanId")
    @Transactional
    public List<PriceDayResponse> replaceRatePlanPrices(
            UUID ratePlanId, ReplacePriceDaysRequest replacePriceDaysRequest) {
        log.info("Получен запрос на изменение цен тарифа: id={}", ratePlanId);

        checkRatePlanExists(ratePlanId);

        List<PriceDayItem> items = replacePriceDaysRequest.getPrices();
        if (items == null || items.isEmpty()) {
            throw validation("Список цен не может быть пустым");
        }

        Set<LocalDate> dates = new HashSet<>();
        for (PriceDayItem item : items) {
            if (item.getDate() == null) {
                throw validation("Дата цены не может быть пустой");
            }
            if (!dates.add(item.getDate())) {
                throw validation("Дата " + item.getDate() + " указана более одного раза");
            }
            if (item.getPrice() == null || item.getPrice().signum() < 0) {
                throw validation("Цена на " + item.getDate() + " должна быть неотрицательной");
            }
            if (item.getCurrency() == null || item.getCurrency().length() != 3) {
                throw validation("Валюта должна содержать 3 символа");
            }
        }

        List<PriceDay> prices = items.stream()
                .map(item -> {
                    PriceDay priceDay = new PriceDay();
                    priceDay.setRatePlanId(ratePlanId);
                    priceDay.setDate(item.getDate());
                    priceDay.setPrice(item.getPrice());
                    priceDay.setCurrency(item.getCurrency());
                    return priceDay;
                })
                .toList();

        priceDayRepository.saveAll(ratePlanId, prices);

        LocalDate from = items.stream().map(PriceDayItem::getDate).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate to = items.stream().map(PriceDayItem::getDate).max(Comparator.naturalOrder()).orElseThrow();

        log.info("Цены тарифа сохранены: id={}, days={}", ratePlanId, prices.size());

        return priceDayRepository.findByRatePlanIdAndDateRange(ratePlanId, from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    private void checkRatePlanExists(UUID ratePlanId) {
        ratePlanRepository.findById(ratePlanId)
                .orElseThrow(() -> new NotFoundException(
                        RatePlanErrorReason.RatePlanNotFoundErrorReason.builder()
                                .id(ratePlanId)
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

    private PriceDayResponse toResponse(PriceDay priceDay) {
        return new PriceDayResponse()
                .date(priceDay.getDate())
                .price(priceDay.getPrice())
                .currency(priceDay.getCurrency());
    }
}
