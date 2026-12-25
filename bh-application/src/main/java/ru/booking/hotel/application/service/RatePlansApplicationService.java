package ru.booking.hotel.application.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRatePlanRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RatePlanResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRatePlanRequest;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.rate.RatePlan;
import ru.booking.hotel.domain.rate.RatePlanRepository;
import ru.booking.hotel.domain.rate.exception.RatePlanErrorReason;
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
public class RatePlansApplicationService {

    RatePlanRepository ratePlanRepository;
    RoomRepository roomRepository;

    @Audit(eventType = "RATE_PLAN_CREATED", targetId = "#result.id")
    @Transactional
    public RatePlanResponse createRatePlan(CreateRatePlanRequest createRatePlanRequest) {
        log.info(
                "Получен запрос на создание тарифа: roomTypeId={}, name={}",
                createRatePlanRequest.getRoomTypeId(),
                createRatePlanRequest.getName()
        );

        roomRepository.findById(createRatePlanRequest.getRoomTypeId())
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(createRatePlanRequest.getRoomTypeId())
                                .build()
                ));

        if (ratePlanRepository.existsByRoomTypeIdAndName(
                createRatePlanRequest.getRoomTypeId(), createRatePlanRequest.getName())) {
            throw new BusinessException(RatePlanErrorReason.RatePlanAlreadyExistsErrorReason.builder()
                    .name(createRatePlanRequest.getName())
                    .build());
        }

        RatePlan ratePlan = new RatePlan();
        ratePlan.setRoomTypeId(createRatePlanRequest.getRoomTypeId());
        ratePlan.setName(createRatePlanRequest.getName());
        ratePlan.setBasePrice(createRatePlanRequest.getBasePrice());
        ratePlan.setSeasonalMarkupPct(defaultZero(createRatePlanRequest.getSeasonalMarkupPct()));
        ratePlan.setDiscountPct(defaultZero(createRatePlanRequest.getDiscountPct()));
        ratePlan.setCancellationPolicy(createRatePlanRequest.getCancellationPolicy());
        ratePlan.setRefundable(createRatePlanRequest.getRefundable());

        ratePlanRepository.save(ratePlan);

        log.info("Тариф создан: id={}, name={}", ratePlan.getId(), ratePlan.getName());

        return toResponse(ratePlan);
    }

    @Transactional(readOnly = true)
    public RatePlanResponse getRatePlan(UUID ratePlanId) {
        log.info("Получен запрос на получение тарифа: id={}", ratePlanId);

        return toResponse(findRatePlan(ratePlanId));
    }

    @Transactional(readOnly = true)
    public List<RatePlanResponse> listRatePlans(UUID roomTypeId, Boolean refundable) {
        log.info("Получен запрос на получение списка тарифов: roomTypeId={}, refundable={}", roomTypeId, refundable);

        return ratePlanRepository.findAll(roomTypeId, refundable).stream()
                .map(this::toResponse)
                .toList();
    }

    @Audit(eventType = "RATE_PLAN_UPDATED", targetId = "#ratePlanId")
    @Transactional
    public RatePlanResponse updateRatePlan(UUID ratePlanId, UpdateRatePlanRequest updateRatePlanRequest) {
        log.info("Получен запрос на обновление тарифа: id={}", ratePlanId);

        RatePlan ratePlan = findRatePlan(ratePlanId);

        if (ratePlanRepository.existsByRoomTypeIdAndNameAndIdNot(
                ratePlan.getRoomTypeId(), updateRatePlanRequest.getName(), ratePlanId)) {
            throw new BusinessException(RatePlanErrorReason.RatePlanAlreadyExistsErrorReason.builder()
                    .name(updateRatePlanRequest.getName())
                    .build());
        }

        ratePlan.setName(updateRatePlanRequest.getName());
        ratePlan.setBasePrice(updateRatePlanRequest.getBasePrice());
        ratePlan.setSeasonalMarkupPct(defaultZero(updateRatePlanRequest.getSeasonalMarkupPct()));
        ratePlan.setDiscountPct(defaultZero(updateRatePlanRequest.getDiscountPct()));
        ratePlan.setCancellationPolicy(updateRatePlanRequest.getCancellationPolicy());
        ratePlan.setRefundable(updateRatePlanRequest.getRefundable());

        RatePlan updatedRatePlan = ratePlanRepository.update(ratePlan);

        log.info("Тариф обновлён: id={}, name={}", updatedRatePlan.getId(), updatedRatePlan.getName());

        return toResponse(updatedRatePlan);
    }

    @Audit(eventType = "RATE_PLAN_DELETED", targetId = "#ratePlanId")
    @Transactional
    public void deleteRatePlan(UUID ratePlanId) {
        log.info("Получен запрос на удаление тарифа: id={}", ratePlanId);

        findRatePlan(ratePlanId);
        ratePlanRepository.deleteById(ratePlanId);

        log.info("Тариф удалён: id={}", ratePlanId);
    }

    private RatePlan findRatePlan(UUID ratePlanId) {
        return ratePlanRepository.findById(ratePlanId)
                .orElseThrow(() -> new NotFoundException(
                        RatePlanErrorReason.RatePlanNotFoundErrorReason.builder()
                                .id(ratePlanId)
                                .build()
                ));
    }

    private BigDecimal defaultZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private RatePlanResponse toResponse(RatePlan ratePlan) {
        return new RatePlanResponse()
                .id(ratePlan.getId())
                .roomTypeId(ratePlan.getRoomTypeId())
                .name(ratePlan.getName())
                .basePrice(ratePlan.getBasePrice())
                .seasonalMarkupPct(ratePlan.getSeasonalMarkupPct())
                .discountPct(ratePlan.getDiscountPct())
                .cancellationPolicy(ratePlan.getCancellationPolicy())
                .refundable(ratePlan.getRefundable());
    }
}
