package ru.booking.hotel.domain.rate.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.rate.PriceDay;

public class PriceDayRowMapper implements RowMapper<PriceDay> {

    @Override
    public PriceDay mapRow(ResultSet rs, int rowNum) throws SQLException {
        PriceDay priceDay = new PriceDay();
        priceDay.setRatePlanId(rs.getObject("rate_plan_id", UUID.class));
        priceDay.setDate(rs.getObject("date", LocalDate.class));
        priceDay.setPrice(rs.getBigDecimal("price"));
        priceDay.setCurrency(rs.getString("currency"));
        return priceDay;
    }
}
