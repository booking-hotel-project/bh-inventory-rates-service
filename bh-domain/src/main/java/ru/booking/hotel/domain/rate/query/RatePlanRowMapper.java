package ru.booking.hotel.domain.rate.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.rate.RatePlan;

public class RatePlanRowMapper implements RowMapper<RatePlan> {

    @Override
    public RatePlan mapRow(ResultSet rs, int rowNum) throws SQLException {
        RatePlan ratePlan = new RatePlan();
        ratePlan.setId(rs.getObject("id", UUID.class));
        ratePlan.setRoomTypeId(rs.getObject("room_type_id", UUID.class));
        ratePlan.setName(rs.getString("name"));
        ratePlan.setBasePrice(rs.getBigDecimal("base_price"));
        ratePlan.setSeasonalMarkupPct(rs.getBigDecimal("seasonal_markup_pct"));
        ratePlan.setDiscountPct(rs.getBigDecimal("discount_pct"));
        ratePlan.setCancellationPolicy(rs.getString("cancellation_policy"));
        ratePlan.setRefundable(rs.getObject("refundable", Boolean.class));
        return ratePlan;
    }
}
