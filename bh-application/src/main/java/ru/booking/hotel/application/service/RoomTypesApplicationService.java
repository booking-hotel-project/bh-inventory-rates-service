package ru.booking.hotel.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ru.safoev.audit.aop.Audit;
import ru.safoev.audit.aop.AuditDetail;
import ru.booking.hotel.application.api.inventoryrates.model.CreateRoomTypeRequest;
import ru.booking.hotel.application.api.inventoryrates.model.RoomTypeResponse;
import ru.booking.hotel.application.api.inventoryrates.model.UpdateRoomTypeRequest;
import ru.booking.hotel.domain.error.BusinessException;
import ru.booking.hotel.domain.error.NotFoundException;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomType;
import ru.booking.hotel.domain.room.exception.RoomErrorReason;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomTypesApplicationService {

    RoomRepository roomRepository;
    ObjectMapper objectMapper;

    @Audit(eventType = "ROOM_TYPE_CREATED", targetId = "#result.id")
    @Transactional
    public RoomTypeResponse createRoomType(CreateRoomTypeRequest createRoomTypeRequest) {
        log.info("Получен запрос на создание типа номера: name={}", createRoomTypeRequest.getName());

        if (roomRepository.existsByName(createRoomTypeRequest.getName())) {
            throw new BusinessException(RoomErrorReason.RoomTypeAlreadyExistsErrorReason.builder()
                    .name(createRoomTypeRequest.getName())
                    .build());
        }

        RoomType roomType = new RoomType();
        roomType.setName(createRoomTypeRequest.getName());
        roomType.setCapacity(createRoomTypeRequest.getCapacity());
        roomType.setAmenities(toJsonNode(createRoomTypeRequest.getAmenities()));

        roomRepository.save(roomType);

        log.info("Тип номера создан: id={}, name={}", roomType.getId(), roomType.getName());

        return toResponse(roomType);
    }

    @Transactional(readOnly = true)
    public RoomTypeResponse getRoomType(UUID roomTypeId) {
        log.info("Получен запрос на получение типа номера: id={}", roomTypeId);

        return toResponse(findRoomType(roomTypeId));
    }

    @Transactional(readOnly = true)
    public List<RoomTypeResponse> listRoomTypes(Integer capacity, List<String> amenities) {
        log.info(
                "Получен запрос на получение списка типов номеров: capacity={}, amenities={}",
                capacity,
                amenities
        );

        return roomRepository.findAll(capacity, amenities).stream()
                .map(this::toResponse)
                .toList();
    }

    @Audit(eventType = "ROOM_TYPE_UPDATED", targetId = "#roomTypeId")
    @Transactional
    public RoomTypeResponse updateRoomType(UUID roomTypeId, UpdateRoomTypeRequest updateRoomTypeRequest) {
        log.info("Получен запрос на обновление типа номера: id={}", roomTypeId);

        RoomType roomType = findRoomType(roomTypeId);

        if (roomRepository.existsByNameAndIdNot(updateRoomTypeRequest.getName(), roomTypeId)) {
            throw new BusinessException(RoomErrorReason.RoomTypeAlreadyExistsErrorReason.builder()
                    .name(updateRoomTypeRequest.getName())
                    .build());
        }

        roomType.setName(updateRoomTypeRequest.getName());
        roomType.setCapacity(updateRoomTypeRequest.getCapacity());
        roomType.setAmenities(toJsonNode(updateRoomTypeRequest.getAmenities()));

        RoomType updatedRoomType = roomRepository.update(roomType);

        log.info("Тип номера обновлён: id={}, name={}", updatedRoomType.getId(), updatedRoomType.getName());

        return toResponse(updatedRoomType);
    }

    @Audit(eventType = "ROOM_TYPE_DELETED", targetId = "#roomTypeId")
    @Transactional
    public void deleteRoomType(UUID roomTypeId) {
        log.info("Получен запрос на удаление типа номера: id={}", roomTypeId);

        findRoomType(roomTypeId);

        if (roomRepository.isReferenced(roomTypeId)) {
            throw new BusinessException(RoomErrorReason.RoomTypeInUseErrorReason.builder()
                    .id(roomTypeId)
                    .build());
        }

        roomRepository.deleteById(roomTypeId);

        log.info("Тип номера удалён: id={}", roomTypeId);
    }

    private RoomType findRoomType(UUID roomTypeId) {
        return roomRepository.findById(roomTypeId)
                .orElseThrow(() -> new NotFoundException(
                        RoomErrorReason.RoomTypeNotFoundErrorReason.builder()
                                .id(roomTypeId)
                                .build()
                ));
    }

    private JsonNode toJsonNode(Set<String> amenities) {
        return amenities == null ? null : objectMapper.valueToTree(amenities);
    }

    private RoomTypeResponse toResponse(RoomType roomType) {
        RoomTypeResponse response = new RoomTypeResponse()
                .id(roomType.getId())
                .name(roomType.getName())
                .capacity(roomType.getCapacity());

        if (roomType.getAmenities() != null && roomType.getAmenities().isArray()) {
            List<String> amenities = new ArrayList<>();
            roomType.getAmenities().forEach(node -> amenities.add(node.asText()));
            response.setAmenities(amenities);
        }

        return response;
    }
}
