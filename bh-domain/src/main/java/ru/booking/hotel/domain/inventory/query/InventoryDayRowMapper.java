package ru.booking.hotel.domain.inventory.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.inventory.InventoryDay;

public class InventoryDayRowMapper implements RowMapper<InventoryDay> {

    @Override
    public InventoryDay mapRow(ResultSet rs, int rowNum) throws SQLException {
        InventoryDay inventoryDay = new InventoryDay();
        inventoryDay.setRoomTypeId(rs.getObject("room_type_id", UUID.class));
        inventoryDay.setDate(rs.getObject("date", LocalDate.class));
        inventoryDay.setTotalRooms(rs.getInt("total_rooms"));
        inventoryDay.setAvailableRooms(rs.getInt("available_rooms"));
        return inventoryDay;
    }
}
