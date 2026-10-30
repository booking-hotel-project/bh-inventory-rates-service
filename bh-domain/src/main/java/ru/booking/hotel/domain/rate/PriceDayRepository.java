package ru.booking.hotel.domain.rate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.rate.query.PriceDayRowMapper;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PriceDayRepository {

    NamedParameterJdbcTemplate jdbcTemplate;

    public List<PriceDay> findByRatePlanIdAndDateRange(
            UUID ratePlanId, LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                """
                SELECT rate_plan_id, date, price, currency
                FROM price_day
                WHERE rate_plan_id = :ratePlanId
                  AND date BETWEEN :from AND :to
                ORDER BY date
                """,
                Map.of("ratePlanId", ratePlanId, "from", from, "to", to),
                new PriceDayRowMapper()
        );
    }

    public void saveAll(UUID ratePlanId, List<PriceDay> prices) {
        if (prices == null || prices.isEmpty()) {
            return;
        }

        MapSqlParameterSource[] batch = prices.stream()
                .map(priceDay -> new MapSqlParameterSource()
                        .addValue("ratePlanId", ratePlanId)
                        .addValue("date", priceDay.getDate())
                        .addValue("price", priceDay.getPrice())
                        .addValue("currency", priceDay.getCurrency()))
                .toArray(MapSqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(
                """
                INSERT INTO price_day (rate_plan_id, date, price, currency)
                VALUES (:ratePlanId, :date, :price, :currency)
                ON CONFLICT (rate_plan_id, date)
                DO UPDATE SET price = EXCLUDED.price, currency = EXCLUDED.currency
                """,
                batch
        );
    }
}
