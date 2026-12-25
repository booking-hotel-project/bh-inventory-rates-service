package ru.booking.hotel.application.api;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import ru.booking.hotel.application.service.OccupancyReportService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/api/v1/inventory/reports")
@RequiredArgsConstructor
@Tag(name = "Inventory reports", description = "Отчёты по загрузке номерного фонда")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryReportController {

    OccupancyReportService occupancyReportService;

    @GetMapping("/occupancy")
    @Operation(summary = "Отчёт о загрузке номерного фонда за период (Excel)")
    public ResponseEntity<byte[]> occupancyReport(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate today = LocalDate.now();
        LocalDate fromDate = from == null ? today : from;
        LocalDate toDate = to == null ? today.plusDays(7) : to;
        if (toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Дата окончания периода не может быть раньше начала");
        }

        byte[] file = occupancyReportService.buildOccupancyReport(fromDate, toDate);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("occupancy-" + fromDate + "-" + toDate + ".xlsx")
                                .build()
                                .toString())
                .body(file);
    }
}
