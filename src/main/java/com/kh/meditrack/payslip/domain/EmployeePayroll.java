package com.kh.meditrack.payslip.domain;

import java.time.Instant;
import java.util.List;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document("employeePayroll")
public class EmployeePayroll {
    @Id private String id;

    private String payrollRunId;
    private String period;
    private String employeeId;
    private String empCode;

    private List<PayrollLineItem> earnings;
    private List<PayrollLineItem> deductions;

    private Double grossEarnings;
    private Double totalDeductions;
    private Double netPay;

    private Instant createdAt;
    private Instant updatedAt;
}
