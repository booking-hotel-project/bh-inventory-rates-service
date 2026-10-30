package ru.booking.hotel.domain.room;

import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.room.query.RoomUnitRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoomUnitRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public RoomUnit save(RoomUnit roomUnit) {
        entityManager.persist(roomUnit);
        return roomUnit;
    }

    public Optional<RoomUnit> findById(UUID id) {
        List<RoomUnit> roomUnits = jdbcTemplate.query(
                """
                SELECT id, room_type_id, room_number, status
                FROM room_unit
                WHERE id = :id
                """,
                Map.of("id", id),
                new RoomUnitRowMapper()
        );
        return roomUnits.stream().findFirst();
    }

    public List<RoomUnit> findAll(UUID roomTypeId, RoomStatus status) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("roomTypeId", roomTypeId, Types.OTHER)
                .addValue("status", status == null ? null : status.name(), Types.VARCHAR);

        return jdbcTemplate.query(
                """
                SELECT id, room_type_id, room_number, status
                FROM room_unit
                WHERE (CAST(:roomTypeId AS uuid) IS NULL OR room_type_id = CAST(:roomTypeId AS uuid))
                  AND (:status IS NULL OR status = :status)
                ORDER BY room_number
                """,
                parameters,
                new RoomUnitRowMapper()
        );
    }

    public RoomUnit update(RoomUnit roomUnit) {
        return entityManager.merge(roomUnit);
    }

    public boolean deleteById(UUID id) {
        RoomUnit roomUnit = entityManager.find(RoomUnit.class, id);
        if (roomUnit == null) {
            return false;
        }
        entityManager.remove(roomUnit);
        return true;
    }

    public boolean existsByRoomNumber(Integer roomNumber) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM room_unit WHERE room_number = :roomNumber)",
                Map.of("roomNumber", roomNumber),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    public boolean existsByRoomNumberAndIdNot(Integer roomNumber, UUID id) {
        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM room_unit WHERE room_number = :roomNumber AND id <> :id
                )
                """,
                Map.of("roomNumber", roomNumber, "id", id),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }
}
