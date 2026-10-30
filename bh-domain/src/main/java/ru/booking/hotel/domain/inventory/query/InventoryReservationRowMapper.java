package ru.booking.hotel.domain.inventory.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.inventory.InventoryReservation;
import ru.booking.hotel.domain.inventory.ReservationStatus;

public class InventoryReservationRowMapper implements RowMapper<InventoryReservation> {

    @Override
    public InventoryReservation mapRow(ResultSet rs, int rowNum) throws SQLException {
        return InventoryReservation.builder()
                .id(rs.getObject("id", UUID.class))
                .bookingId(rs.getObject("booking_id", UUID.class))
                .roomTypeId(rs.getObject("room_type_id", UUID.class))
                .checkIn(rs.getObject("check_in", LocalDate.class))
                .checkOut(rs.getObject("check_out", LocalDate.class))
                .quantity(rs.getInt("quantity"))
                .status(ReservationStatus.valueOf(rs.getString("status")))
                .createdAt(rs.getObject("created_at", OffsetDateTime.class))
                .updatedAt(rs.getObject("updated_at", OffsetDateTime.class))
                .build();
    }
}
