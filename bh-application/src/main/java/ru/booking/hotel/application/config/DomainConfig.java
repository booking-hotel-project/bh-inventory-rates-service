package ru.booking.hotel.application.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.inventory.InventoryReservationRepository;
import ru.booking.hotel.domain.rate.PriceDayRepository;
import ru.booking.hotel.domain.rate.RatePlanRepository;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomUnitRepository;

import jakarta.persistence.EntityManager;

@Configuration
public class DomainConfig {

    @Bean
    public RoomRepository roomRepository(EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new RoomRepository(entityManager, jdbcTemplate);
    }

    @Bean
    public RoomUnitRepository roomUnitRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new RoomUnitRepository(entityManager, jdbcTemplate);
    }

    @Bean
    public RatePlanRepository ratePlanRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new RatePlanRepository(entityManager, jdbcTemplate);
    }

    @Bean
    public PriceDayRepository priceDayRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new PriceDayRepository(jdbcTemplate);
    }

    @Bean
    public InventoryDayRepository inventoryDayRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new InventoryDayRepository(jdbcTemplate);
    }

    @Bean
    public InventoryReservationRepository inventoryReservationRepository(
            EntityManager entityManager, NamedParameterJdbcTemplate jdbcTemplate) {
        return new InventoryReservationRepository(entityManager, jdbcTemplate);
    }
}
