package ru.booking.hotel.application.service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.booking.hotel.domain.inventory.InventoryDay;
import ru.booking.hotel.domain.inventory.InventoryDayRepository;
import ru.booking.hotel.domain.room.RoomRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OccupancyReportService {

    InventoryDayRepository inventoryDayRepository;
    RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public byte[] buildOccupancyReport(LocalDate from, LocalDate to) {
        List<InventoryDay> days = inventoryDayRepository.findByDateRange(from, to);
        Map<UUID, String> roomTypeNames = roomRepository.findAll(null, null).stream()
                .collect(Collectors.toMap(
                        roomType -> roomType.getId(),
                        roomType -> roomType.getName()
                ));

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Occupancy");
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] headers = {
                    "Room type ID", "Room type", "Date",
                    "Total rooms", "Available rooms", "Occupied rooms", "Occupancy %"
            };
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (InventoryDay day : days) {
                int total = day.getTotalRooms() == null ? 0 : day.getTotalRooms();
                int available = day.getAvailableRooms() == null ? 0 : day.getAvailableRooms();
                int occupied = Math.max(total - available, 0);
                double occupancy = total == 0 ? 0.0 : (occupied * 100.0) / total;

                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(String.valueOf(day.getRoomTypeId()));
                row.createCell(1).setCellValue(roomTypeNames.getOrDefault(
                        day.getRoomTypeId(), "Неизвестный тип"));
                row.createCell(2).setCellValue(String.valueOf(day.getDate()));
                row.createCell(3).setCellValue(total);
                row.createCell(4).setCellValue(available);
                row.createCell(5).setCellValue(occupied);
                row.createCell(6).setCellValue(occupancy);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Не удалось сформировать отчёт по загрузке", ex);
        }
    }
}
