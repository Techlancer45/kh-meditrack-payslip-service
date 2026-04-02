package com.kh.meditrack.payslip.service;

import com.kh.meditrack.payslip.api.generated.model.*;
import org.springframework.web.multipart.MultipartFile;

public interface PayrollRunService {
    PayrollRunResponse create(PayrollRunCreateRequest req);
    PayrollRunListResponse list();
    UploadResultResponse uploadCsv(String payrollRunId, MultipartFile file);
    PayrollRunResponse publish(String payrollRunId);
}
