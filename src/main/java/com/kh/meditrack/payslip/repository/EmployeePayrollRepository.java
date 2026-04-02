package com.kh.meditrack.payslip.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.kh.meditrack.payslip.domain.EmployeePayroll;

public interface EmployeePayrollRepository extends MongoRepository<EmployeePayroll, String> {
    Optional<EmployeePayroll> findByEmployeeIdAndPeriod(String employeeId, String period);
    List<EmployeePayroll> findByEmployeeIdOrderByPeriodDesc(String employeeId);
}
