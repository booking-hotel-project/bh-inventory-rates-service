package ru.booking.hotel.domain.rate;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.rate.query.RatePlanRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RatePlanRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public RatePlan save(RatePlan ratePlan) {
        entityManager.persist(ratePlan);
        return ratePlan;
    }

    public Optional<RatePlan> findById(UUID id) {
        List<RatePlan> ratePlans = jdbcTemplate.query(
                """
                SELECT id, room_type_id, name, base_price, seasonal_markup_pct,
                       discount_pct, cancellation_policy, refundable
                FROM rate_plan
                WHERE id = :id
                """,
                Map.of("id", id),
                new RatePlanRowMapper()
        );
        return ratePlans.stream().findFirst();
    }

    public Optional<RatePlanCancellationPolicy> findCancellationPolicy(UUID id) {
        List<RatePlanCancellationPolicy> policies = jdbcTemplate.query(
                """
                SELECT id, refundable, cancellation_policy,
                       free_cancellation_hours, late_cancellation_fee_pct
                FROM rate_plan
                WHERE id = :id
                """,
                Map.of("id", id),
                (rs, rowNum) -> new RatePlanCancellationPolicy(
                        rs.getObject("id", UUID.class),
                        rs.getBoolean("refundable"),
                        rs.getString("cancellation_policy"),
                        rs.getInt("free_cancellation_hours"),
                        rs.getBigDecimal("late_cancellation_fee_pct")
                )
        );
        return policies.stream().findFirst();
    }

    public List<RatePlan> findAll(UUID roomTypeId, Boolean refundable) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("roomTypeId", roomTypeId, Types.OTHER)
                .addValue("refundable", refundable, Types.BOOLEAN);

        return jdbcTemplate.query(
                """
                SELECT id, room_type_id, name, base_price, seasonal_markup_pct,
                       discount_pct, cancellation_policy, refundable
                FROM rate_plan
                WHERE (CAST(:roomTypeId AS uuid) IS NULL OR room_type_id = CAST(:roomTypeId AS uuid))
                  AND (:refundable IS NULL OR refundable = :refundable)
                ORDER BY name
                """,
                parameters,
                new RatePlanRowMapper()
        );
    }

    public List<RatePlan> findAllByRoomTypeIds(List<UUID> roomTypeIds, Boolean refundable) {
        if (roomTypeIds == null || roomTypeIds.isEmpty()) {
            return List.of();
        }

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("roomTypeIds", roomTypeIds)
                .addValue("refundable", refundable, Types.BOOLEAN);

        return jdbcTemplate.query(
                """
                SELECT id, room_type_id, name, base_price, seasonal_markup_pct,
                       discount_pct, cancellation_policy, refundable
                FROM rate_plan
                WHERE room_type_id IN (:roomTypeIds)
                  AND (:refundable IS NULL OR refundable = :refundable)
                ORDER BY room_type_id, name
                """,
                parameters,
                new RatePlanRowMapper()
        );
    }

    public RatePlan update(RatePlan ratePlan) {
        return entityManager.merge(ratePlan);
    }

    public boolean deleteById(UUID id) {
        RatePlan ratePlan = entityManager.find(RatePlan.class, id);
        if (ratePlan == null) {
            return false;
        }
        entityManager.remove(ratePlan);
        return true;
    }

    public boolean existsByRoomTypeIdAndName(UUID roomTypeId, String name) {
        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM rate_plan WHERE room_type_id = :roomTypeId AND name = :name
                )
                """,
                Map.of("roomTypeId", roomTypeId, "name", name),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    public boolean existsByRoomTypeIdAndNameAndIdNot(UUID roomTypeId, String name, UUID id) {
        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM rate_plan
                    WHERE room_type_id = :roomTypeId AND name = :name AND id <> :id
                )
                """,
                Map.of("roomTypeId", roomTypeId, "name", name, "id", id),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }
}
