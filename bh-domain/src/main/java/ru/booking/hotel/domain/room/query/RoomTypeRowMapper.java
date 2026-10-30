package ru.booking.hotel.domain.room.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ru.booking.hotel.domain.room.RoomType;

public class RoomTypeRowMapper implements RowMapper<RoomType> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public RoomType mapRow(ResultSet rs, int rowNum) throws SQLException {
        RoomType roomType = new RoomType();
        roomType.setId(rs.getObject("id", UUID.class));
        roomType.setName(rs.getString("name"));
        roomType.setCapacity(rs.getInt("capacity"));

        String amenities = rs.getString("amenities");
        if (amenities != null) {
            try {
                roomType.setAmenities(OBJECT_MAPPER.readTree(amenities));
            } catch (JsonProcessingException e) {
                throw new SQLException("Не удалось прочитать amenities для room_type", e);
            }
        }
        return roomType;
    }
}
