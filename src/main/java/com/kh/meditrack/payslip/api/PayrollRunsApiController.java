package com.kh.meditrack.payslip.api;

import com.kh.meditrack.payslip.api.generated.PayrollRunsApi;
import com.kh.meditrack.payslip.api.generated.model.*;
import com.kh.meditrack.payslip.service.PayrollRunService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class PayrollRunsApiController implements PayrollRunsApi {

    private final PayrollRunService service;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payroll:write')")
    public ResponseEntity<PayrollRunResponse> createPayrollRun(@Valid PayrollRunCreateRequest payrollRunCreateRequest) {
        return ResponseEntity.status(201).body(service.create(payrollRunCreateRequest));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payroll:write')")
    public ResponseEntity<PayrollRunListResponse> listPayrollRuns() {
        return ResponseEntity.ok(service.list());
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payroll:write')")
    public ResponseEntity<UploadResultResponse> uploadPayrollCsv(String id, MultipartFile file) {
        return ResponseEntity.ok(service.uploadCsv(id, file));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_payroll:write')")
    public ResponseEntity<PayrollRunResponse> publishPayrollRun(String id) {
        return ResponseEntity.ok(service.publish(id));
    }
}
