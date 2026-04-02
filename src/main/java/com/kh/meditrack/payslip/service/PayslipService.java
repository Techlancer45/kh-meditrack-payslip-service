package com.kh.meditrack.payslip.service;

import com.kh.meditrack.payslip.api.generated.model.*;

public interface PayslipService {
    PayslipListResponse listPayslips(String employeeId);
    PayslipSummaryResponse getSummary(String employeeId, String period);
    PayslipDocumentResponse generatePdf(String employeeId, String period);
    byte[] downloadPdf(String employeeId, String period);
    String getPdfFilename(String employeeId, String period);
}
