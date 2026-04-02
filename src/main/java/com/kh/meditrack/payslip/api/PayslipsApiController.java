package com.kh.meditrack.payslip.api;

import com.kh.meditrack.payslip.api.generated.PayslipsApi;
import com.kh.meditrack.payslip.api.generated.model.*;
import com.kh.meditrack.payslip.service.PayslipService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PayslipsApiController implements PayslipsApi {

    private final PayslipService service;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payslip:read')")
    public ResponseEntity<PayslipListResponse> listPayslips(@Valid String employeeId) {
        return ResponseEntity.ok(service.listPayslips(employeeId));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payslip:read')")
    public ResponseEntity<PayslipSummaryResponse> getPayslipSummary(String period, @Valid String employeeId) {
        return ResponseEntity.ok(service.getSummary(employeeId, period));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payslip:generate')")
    public ResponseEntity<PayslipDocumentResponse> generatePayslipPdf(String period, @Valid String employeeId) {
        return ResponseEntity.ok(service.generatePdf(employeeId, period));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payslip:read')")
    public ResponseEntity<Resource> downloadPayslipPdf(
            String period,
            @NotNull @Valid String employeeId
    ) {
        byte[] pdf = service.downloadPdf(employeeId, period);
        String filename = service.getPdfFilename(employeeId, period);

        Resource resource = new ByteArrayResource(pdf);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());

        return ResponseEntity.ok()
                .headers(headers)
                .contentLength(pdf.length)
                .body(resource);
    }
}
