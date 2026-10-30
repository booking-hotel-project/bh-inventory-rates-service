package ru.booking.hotel.domain.room;

import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.room.query.RoomTypeRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public RoomType save(RoomType roomType) {
        entityManager.persist(roomType);
        return roomType;
    }

    public Optional<RoomType> findById(UUID id) {
        List<RoomType> roomTypes = jdbcTemplate.query(
                "SELECT id, name, capacity, amenities FROM room_type WHERE id = :id",
                Map.of("id", id),
                new RoomTypeRowMapper()
        );
        return roomTypes.stream().findFirst();
    }

    public List<RoomType> findAll(Integer capacity, List<String> amenities) {
        return findAll(capacity, amenities, null);
    }

    public List<RoomType> findAll(Integer capacity, List<String> amenities, UUID roomTypeId) {
        String amenitiesCsv = amenities == null || amenities.isEmpty()
                ? null
                : String.join(",", amenities);

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("capacity", capacity, Types.INTEGER)
                .addValue("amenitiesCsv", amenitiesCsv, Types.VARCHAR)
                .addValue("roomTypeId", roomTypeId, Types.OTHER);

        return jdbcTemplate.query(
                """
                SELECT id, name, capacity, amenities
                FROM room_type
                WHERE (:capacity IS NULL OR capacity >= :capacity)
                  AND (:amenitiesCsv IS NULL OR amenities @> to_jsonb(string_to_array(:amenitiesCsv, ',')))
                  AND (CAST(:roomTypeId AS uuid) IS NULL OR id = CAST(:roomTypeId AS uuid))
                ORDER BY name
                """,
                parameters,
                new RoomTypeRowMapper()
        );
    }

    public RoomType update(RoomType roomType) {
        return entityManager.merge(roomType);
    }

    public boolean deleteById(UUID id) {
        RoomType roomType = entityManager.find(RoomType.class, id);
        if (roomType == null) {
            return false;
        }
        entityManager.remove(roomType);
        return true;
    }

    public boolean existsByName(String name) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM room_type WHERE name = :name)",
                Map.of("name", name),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    public boolean existsByNameAndIdNot(String name, UUID id) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM room_type WHERE name = :name AND id <> :id)",
                Map.of("name", name, "id", id),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    public boolean isReferenced(UUID roomTypeId) {
        Boolean referenced = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (SELECT 1 FROM room_unit WHERE room_type_id = :roomTypeId)
                    OR EXISTS (SELECT 1 FROM rate_plan WHERE room_type_id = :roomTypeId)
                    OR EXISTS (SELECT 1 FROM inventory_reservation WHERE room_type_id = :roomTypeId)
                """,
                Map.of("roomTypeId", roomTypeId),
                Boolean.class
        );
        return Boolean.TRUE.equals(referenced);
    }
}
