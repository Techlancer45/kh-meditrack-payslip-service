package com.kh.meditrack.payslip.domain;

import lombok.Data;

@Data
public class PayrollLineItem {
    private String componentType; // EARNING/DEDUCTION
    private String componentCode;
    private String componentName;
    private Double amount;
}
