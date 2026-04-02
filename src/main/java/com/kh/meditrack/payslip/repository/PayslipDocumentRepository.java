package com.kh.meditrack.payslip.repository;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.kh.meditrack.payslip.domain.PayslipDocument;

public interface PayslipDocumentRepository extends MongoRepository<PayslipDocument, String> {
    Optional<PayslipDocument> findByEmployeeIdAndPeriod(String employeeId, String period);
}
