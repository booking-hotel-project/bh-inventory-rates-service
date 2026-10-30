package ru.booking.hotel.application.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;

import ru.booking.hotel.application.api.inventoryrates.model.AvailabilityResponse;
import ru.booking.hotel.domain.error.CommonErrorReason;
import ru.booking.hotel.domain.error.ValidationException;
import ru.booking.hotel.domain.inventory.InventoryDay;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.rate.PriceDay;
import ru.booking.hotel.domain.rate.PriceDayRepository;
import ru.booking.hotel.domain.rate.RatePlan;
import ru.booking.hotel.domain.rate.RatePlanRepository;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomType;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AvailabilityApplicationService {

    RoomRepository roomRepository;
    RatePlanRepository ratePlanRepository;
    PriceDayRepository priceDayRepository;
    InventoryDayRepository inventoryDayRepository;

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> searchAvailability(
            LocalDate checkIn,
            LocalDate checkOut,
            Integer guests,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            List<String> amenities,
            UUID roomTypeId,
            Boolean refundable) {
        log.info(
                "Получен запрос на поиск доступности: checkIn={}, checkOut={}, guests={}, roomTypeId={}",
                checkIn,
                checkOut,
                guests,
                roomTypeId
        );

        int nights = validateAndGetNights(checkIn, checkOut, guests, minPrice, maxPrice);

        List<RoomType> roomTypes = roomRepository.findAll(guests, amenities, roomTypeId);
        if (roomTypes.isEmpty()) {
            return List.of();
        }

        Map<UUID, RoomType> roomTypesById = new HashMap<>();
        List<UUID> roomTypeIds = new ArrayList<>();
        for (RoomType roomType : roomTypes) {
            roomTypesById.put(roomType.getId(), roomType);
            roomTypeIds.add(roomType.getId());
        }

        Map<UUID, List<InventoryDay>> inventoryByRoomType = new HashMap<>();
        for (UUID id : roomTypeIds) {
            inventoryByRoomType.put(
                    id,
                    inventoryDayRepository.findByRoomTypeIdAndDateRange(
                            id, checkIn, checkOut.minusDays(1))
            );
        }

        List<RatePlan> ratePlans = ratePlanRepository.findAllByRoomTypeIds(roomTypeIds, refundable);
        List<AvailabilityResponse> offers = new ArrayList<>();

        for (RatePlan ratePlan : ratePlans) {
            RoomType roomType = roomTypesById.get(ratePlan.getRoomTypeId());
            if (roomType == null) {
                continue;
            }

            List<InventoryDay> inventoryDays = inventoryByRoomType.get(roomType.getId());
            if (inventoryDays == null || inventoryDays.size() != nights) {
                continue;
            }

            int availableRooms = inventoryDays.stream()
                    .mapToInt(InventoryDay::getAvailableRooms)
                    .min()
                    .orElse(0);
            if (availableRooms <= 0) {
                continue;
            }

            List<PriceDay> prices = priceDayRepository.findByRatePlanIdAndDateRange(
                    ratePlan.getId(), checkIn, checkOut.minusDays(1));
            if (prices.size() != nights) {
                continue;
            }

            BigDecimal totalPrice = prices.stream()
                    .map(PriceDay::getPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal pricePerNight = totalPrice.divide(
                    BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);

            if (!matchesPrice(pricePerNight, minPrice, maxPrice)) {
                continue;
            }

            offers.add(toResponse(
                    roomType,
                    ratePlan,
                    prices,
                    checkIn,
                    checkOut,
                    nights,
                    availableRooms,
                    pricePerNight,
                    totalPrice
            ));
        }

        offers.sort(Comparator
                .comparing(AvailabilityResponse::getTotalPrice)
                .thenComparing(AvailabilityResponse::getRoomTypeName)
                .thenComparing(AvailabilityResponse::getRatePlanName));

        log.info("Найдено предложений: {}", offers.size());

        return offers;
    }

    private int validateAndGetNights(
            LocalDate checkIn,
            LocalDate checkOut,
            Integer guests,
            BigDecimal minPrice,
            BigDecimal maxPrice) {
        if (checkIn == null || checkOut == null) {
            throw validation("Даты заезда и выезда обязательны");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw validation("Дата выезда должна быть позже даты заезда");
        }
        if (guests == null || guests < 1) {
            throw validation("Количество гостей должно быть не меньше 1");
        }
        if (minPrice != null && minPrice.signum() < 0) {
            throw validation("Минимальная цена не может быть отрицательной");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw validation("Максимальная цена не может быть отрицательной");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw validation("Минимальная цена не может быть больше максимальной");
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > 365) {
            throw validation("Период проживания не может превышать 365 ночей");
        }

        return (int) nights;
    }

    private boolean matchesPrice(BigDecimal pricePerNight, BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && pricePerNight.compareTo(minPrice) < 0) {
            return false;
        }
        return maxPrice == null || pricePerNight.compareTo(maxPrice) <= 0;
    }

    private AvailabilityResponse toResponse(
            RoomType roomType,
            RatePlan ratePlan,
            List<PriceDay> prices,
            LocalDate checkIn,
            LocalDate checkOut,
            int nights,
            int availableRooms,
            BigDecimal pricePerNight,
            BigDecimal totalPrice) {
        return new AvailabilityResponse()
                .roomTypeId(roomType.getId())
                .roomTypeName(roomType.getName())
                .capacity(roomType.getCapacity())
                .amenities(toAmenities(roomType.getAmenities()))
                .ratePlanId(ratePlan.getId())
                .ratePlanName(ratePlan.getName())
                .availableRooms(availableRooms)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .nights(nights)
                .pricePerNight(pricePerNight)
                .totalPrice(totalPrice)
                .currency(prices.get(0).getCurrency())
                .refundable(ratePlan.getRefundable())
                .cancellationPolicy(ratePlan.getCancellationPolicy());
    }

    private List<String> toAmenities(JsonNode amenities) {
        if (amenities == null || !amenities.isArray()) {
            return List.of();
        }

        List<String> result = new ArrayList<>();
        amenities.forEach(node -> result.add(node.asText()));
        return result;
    }

    private ValidationException validation(String message) {
        return new ValidationException(CommonErrorReason.InvalidRequestErrorReason.builder()
                .message(message)
                .build());
    }
}
