package com.kh.meditrack.payslip.domain;

import java.time.Instant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document("payslipDocuments")
public class PayslipDocument {
    @Id private String id;

    private String employeeId;
    private String period;

    private String fileId; // GridFS id
    private Integer version;
    private Instant generatedAt;
}
