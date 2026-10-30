package ru.booking.hotel.domain.room.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import ru.booking.hotel.domain.room.RoomStatus;
import ru.booking.hotel.domain.room.RoomUnit;

public class RoomUnitRowMapper implements RowMapper<RoomUnit> {

    @Override
    public RoomUnit mapRow(ResultSet rs, int rowNum) throws SQLException {
        RoomUnit roomUnit = new RoomUnit();
        roomUnit.setId(rs.getObject("id", UUID.class));
        roomUnit.setRoomTypeId(rs.getObject("room_type_id", UUID.class));
        roomUnit.setRoomNumber(rs.getInt("room_number"));
        roomUnit.setStatus(RoomStatus.valueOf(rs.getString("status")));
        return roomUnit;
    }
}
