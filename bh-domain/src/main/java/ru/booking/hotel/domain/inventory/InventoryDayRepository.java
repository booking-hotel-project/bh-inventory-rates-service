package ru.booking.hotel.domain.inventory;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.inventory.query.InventoryDayRowMapper;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryDayRepository {

    NamedParameterJdbcTemplate jdbcTemplate;

    public List<InventoryDay> findByRoomTypeIdAndDateRange(
            UUID roomTypeId, LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                """
                SELECT room_type_id, date, total_rooms, available_rooms
                FROM inventory_day
                WHERE room_type_id = :roomTypeId
                  AND date BETWEEN :from AND :to
                ORDER BY date
                """,
                Map.of("roomTypeId", roomTypeId, "from", from, "to", to),
                new InventoryDayRowMapper()
        );
    }

    public List<InventoryDay> findByDateRange(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                """
                SELECT room_type_id, date, total_rooms, available_rooms
                FROM inventory_day
                WHERE date BETWEEN :from AND :to
                ORDER BY room_type_id, date
                """,
                Map.of("from", from, "to", to),
                new InventoryDayRowMapper()
        );
    }

    public void saveAll(UUID roomTypeId, List<InventoryDay> days) {
        if (days == null || days.isEmpty()) {
            return;
        }

        MapSqlParameterSource[] batch = days.stream()
                .map(inventoryDay -> new MapSqlParameterSource()
                        .addValue("roomTypeId", roomTypeId)
                        .addValue("date", inventoryDay.getDate())
                        .addValue("totalRooms", inventoryDay.getTotalRooms())
                        .addValue("availableRooms", inventoryDay.getAvailableRooms()))
                .toArray(MapSqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(
                """
                INSERT INTO inventory_day (room_type_id, date, total_rooms, available_rooms)
                VALUES (:roomTypeId, :date, :totalRooms, :availableRooms)
                ON CONFLICT (room_type_id, date)
                DO UPDATE SET total_rooms = EXCLUDED.total_rooms,
                              available_rooms = EXCLUDED.available_rooms
                """,
                batch
        );
    }

    public void adjustRoomUnits(
            UUID roomTypeId, int totalDelta, int availableDelta, LocalDate fromDate) {
        if (totalDelta == 0 && availableDelta == 0) {
            return;
        }

        jdbcTemplate.update(
                """
                UPDATE inventory_day
                SET total_rooms = GREATEST(0, total_rooms + :totalDelta),
                    available_rooms = LEAST(
                        GREATEST(0, total_rooms + :totalDelta),
                        GREATEST(0, available_rooms + :availableDelta)
                    )
                WHERE room_type_id = :roomTypeId
                  AND date >= :fromDate
                """,
                new MapSqlParameterSource()
                        .addValue("totalDelta", totalDelta)
                        .addValue("availableDelta", availableDelta)
                        .addValue("roomTypeId", roomTypeId)
                        .addValue("fromDate", fromDate)
        );
    }

    /**
     * Резервирует количество номеров на каждую ночь периода.
     * Возвращает количество обновлённых ночей. Если хотя бы на одну ночь
     * не хватает остатка, строка не обновляется — транзакция вызывает rollback.
     */
    public int reserve(
            UUID roomTypeId, LocalDate checkIn, LocalDate checkOutExclusive, int quantity) {
        return jdbcTemplate.update(
                """
                UPDATE inventory_day
                SET available_rooms = available_rooms - :quantity
                WHERE room_type_id = :roomTypeId
                  AND date >= :checkIn
                  AND date < :checkOut
                  AND available_rooms >= :quantity
                """,
                new MapSqlParameterSource()
                        .addValue("quantity", quantity)
                        .addValue("roomTypeId", roomTypeId)
                        .addValue("checkIn", checkIn)
                        .addValue("checkOut", checkOutExclusive)
        );
    }

    public int release(
            UUID roomTypeId, LocalDate checkIn, LocalDate checkOutExclusive, int quantity) {
        return jdbcTemplate.update(
                """
                UPDATE inventory_day
                SET available_rooms = LEAST(total_rooms, available_rooms + :quantity)
                WHERE room_type_id = :roomTypeId
                  AND date >= :checkIn
                  AND date < :checkOut
                """,
                new MapSqlParameterSource()
                        .addValue("quantity", quantity)
                        .addValue("roomTypeId", roomTypeId)
                        .addValue("checkIn", checkIn)
                        .addValue("checkOut", checkOutExclusive)
        );
    }
}
