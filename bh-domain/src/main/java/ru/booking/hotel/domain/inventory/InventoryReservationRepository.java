package ru.booking.hotel.domain.inventory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.inventory.query.InventoryReservationRowMapper;

import jakarta.persistence.EntityManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryReservationRepository {

    EntityManager entityManager;
    NamedParameterJdbcTemplate jdbcTemplate;

    public InventoryReservation save(InventoryReservation reservation) {
        entityManager.persist(reservation);
        return reservation;
    }

    public Optional<InventoryReservation> findByBookingId(UUID bookingId) {
        List<InventoryReservation> reservations = jdbcTemplate.query(
                """
                SELECT id, booking_id, room_type_id, check_in, check_out, quantity,
                       status, created_at, updated_at
                FROM inventory_reservation
                WHERE booking_id = :bookingId
                """,
                Map.of("bookingId", bookingId),
                new InventoryReservationRowMapper()
        );
        return reservations.stream().findFirst();
    }

    public InventoryReservation update(InventoryReservation reservation) {
        return entityManager.merge(reservation);
    }
}
