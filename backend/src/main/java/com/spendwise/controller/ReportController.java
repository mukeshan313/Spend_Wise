package com.spendwise.controller;

import com.spendwise.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    /** GET /api/reports/monthly?month=2026-05 — downloads a PDF */
    @GetMapping("/monthly")
    public ResponseEntity<byte[]> monthlyReport(@RequestParam(required = false) String month) {
        byte[] pdf = reportService.generateMonthlyReport(month);

        String monthValue = (month == null || month.isBlank())
                ? LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
                : month.trim();
        String filename = "cashcompass-report-" + monthValue + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentLength(pdf.length);

        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
