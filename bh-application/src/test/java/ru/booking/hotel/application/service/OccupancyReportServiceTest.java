package ru.booking.hotel.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.booking.hotel.domain.inventory.InventoryDay;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.room.RoomRepository;
import ru.booking.hotel.domain.room.RoomType;

@ExtendWith(MockitoExtension.class)
class OccupancyReportServiceTest {

    @Mock
    InventoryDayRepository inventoryDayRepository;

    @Mock
    RoomRepository roomRepository;

    @InjectMocks
    OccupancyReportService service;

    @Test
    void buildsNonEmptyOccupancyXlsx() {
        UUID roomTypeId = UUID.randomUUID();
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 3);

        RoomType roomType = new RoomType();
        roomType.setId(roomTypeId);
        roomType.setName("Стандарт");

        when(inventoryDayRepository.findByDateRange(from, to)).thenReturn(List.of(
                new InventoryDay(roomTypeId, from, 5, 3)
        ));
        when(roomRepository.findAll(null, null)).thenReturn(List.of(roomType));

        byte[] report = service.buildOccupancyReport(from, to);

        assertTrue(report.length > 100);
        assertEquals('P', (char) report[0]);
        assertEquals('K', (char) report[1]);
    }
}
