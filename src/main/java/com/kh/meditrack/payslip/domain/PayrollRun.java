package com.kh.meditrack.payslip.domain;

import java.time.Instant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document("payrollRuns")
public class PayrollRun {
    @Id private String id;
    private String period; // YYYY-MM
    private String status; // DRAFT/PUBLISHED
    private Instant uploadedAt;
    private Instant publishedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
