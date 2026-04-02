package com.kh.meditrack.payslip.repository;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.kh.meditrack.payslip.domain.PayrollRun;

public interface PayrollRunRepository extends MongoRepository<PayrollRun, String> {
    Optional<PayrollRun> findByPeriod(String period);
}
