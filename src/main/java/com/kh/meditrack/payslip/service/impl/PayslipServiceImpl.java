package com.kh.meditrack.payslip.service.impl;

import com.kh.meditrack.payslip.api.generated.model.*;
import com.kh.meditrack.payslip.domain.*;
import com.kh.meditrack.payslip.repository.*;
import com.kh.meditrack.payslip.service.PayslipService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PayslipServiceImpl implements PayslipService {

    private final EmployeePayrollRepository payrollRepo;
    private final PayslipDocumentRepository docRepo;
    private final GridFsTemplate gridFsTemplate;

    @Override
    public PayslipListResponse listPayslips(String employeeId) {
        List<EmployeePayroll> list = payrollRepo.findByEmployeeIdOrderByPeriodDesc(employeeId);

        PayslipListResponse resp = new PayslipListResponse();
        resp.setItems(list.stream().map(ep -> {
            PayslipListItem i = new PayslipListItem();
            i.setPeriod(ep.getPeriod());
            i.setNetPay(ep.getNetPay());
            i.setPdfAvailable(docRepo.findByEmployeeIdAndPeriod(employeeId, ep.getPeriod()).isPresent());
            return i;
        }).toList());
        return resp;
    }

    @Override
    public PayslipSummaryResponse getSummary(String employeeId, String period) {
        EmployeePayroll ep = payrollRepo.findByEmployeeIdAndPeriod(employeeId, period)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll not found"));

        PayslipSummaryResponse r = new PayslipSummaryResponse();
        r.setEmployeeId(employeeId);
        r.setPeriod(period);

        r.setEarnings(ep.getEarnings() == null ? null : ep.getEarnings().stream().map(this::toApi).toList());
        r.setDeductions(ep.getDeductions() == null ? null : ep.getDeductions().stream().map(this::toApi).toList());

        r.setGrossEarnings(ep.getGrossEarnings());
        r.setTotalDeductions(ep.getTotalDeductions());
        r.setNetPay(ep.getNetPay());
        return r;
    }

    @Override
    public PayslipDocumentResponse generatePdf(String employeeId, String period) {
        EmployeePayroll ep = payrollRepo.findByEmployeeIdAndPeriod(employeeId, period)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll not found"));

        // if already generated, return existing
        var existing = docRepo.findByEmployeeIdAndPeriod(employeeId, period);
        if (existing.isPresent()) {
            PayslipDocument d = existing.get();
            PayslipDocumentResponse resp = new PayslipDocumentResponse();
            resp.setEmployeeId(employeeId);
            resp.setPeriod(period);
            resp.setFileId(d.getFileId());
            resp.setGeneratedAt(d.getGeneratedAt() != null ? d.getGeneratedAt().atOffset(ZoneOffset.UTC) : null);
            return resp;
        }

        byte[] pdf = renderPdf(ep);
        String filename = getPdfFilename(employeeId, period);

        ObjectId fileId = gridFsTemplate.store(new ByteArrayInputStream(pdf), filename, "application/pdf");

        PayslipDocument doc = new PayslipDocument();
        doc.setEmployeeId(employeeId);
        doc.setPeriod(period);
        doc.setFileId(fileId.toHexString());
        doc.setVersion(1);
        doc.setGeneratedAt(Instant.now());
        docRepo.save(doc);

        PayslipDocumentResponse resp = new PayslipDocumentResponse();
        resp.setEmployeeId(employeeId);
        resp.setPeriod(period);
        resp.setFileId(doc.getFileId());
        resp.setGeneratedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return resp;
    }

    @Override
    public byte[] downloadPdf(String employeeId, String period) {
        PayslipDocument doc = docRepo.findByEmployeeIdAndPeriod(employeeId, period)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip PDF not generated"));

        ObjectId fileId = new ObjectId(doc.getFileId());
        var gridFile = gridFsTemplate.findOne(new Query(Criteria.where("_id").is(fileId)));
        if (gridFile == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file missing in GridFS");

        try (var in = gridFsTemplate.getResource(gridFile).getInputStream()) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read PDF: " + e.getMessage(), e);
        }
    }

    @Override
    public String getPdfFilename(String employeeId, String period) {
        return "KH_MediTrack_Payslip_" + employeeId + "_" + period + ".pdf";
    }

    private byte[] renderPdf(EmployeePayroll ep) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float y = 760;

                y = header(cs, y, "KH MediTrack Payslip");
                y = text(cs, y, "Employee: " + ep.getEmployeeId());
                y = text(cs, y, "Period: " + ep.getPeriod());
                y = text(cs, y, "Net Pay: " + money(ep.getNetPay()));

                y -= 10;
                y = header(cs, y, "Earnings");
                y = table(cs, y, ep.getEarnings());

                y -= 10;
                y = header(cs, y, "Deductions");
                y = table(cs, y, ep.getDeductions());

                y -= 10;
                y = text(cs, y, "Gross Earnings: " + money(ep.getGrossEarnings()));
                y = text(cs, y, "Total Deductions: " + money(ep.getTotalDeductions()));
                y = text(cs, y, "Net Pay: " + money(ep.getNetPay()));
            }

            doc.save(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF generation failed: " + e.getMessage(), e);
        }
    }

    private float header(PDPageContentStream cs, float y, String t) throws Exception {
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA_BOLD, 13);
        cs.newLineAtOffset(50, y);
        cs.showText(t);
        cs.endText();
        return y - 18;
    }

    private float text(PDPageContentStream cs, float y, String t) throws Exception {
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA, 11);
        cs.newLineAtOffset(50, y);
        cs.showText(t);
        cs.endText();
        return y - 14;
    }

    private float table(PDPageContentStream cs, float y, List<PayrollLineItem> items) throws Exception {
        if (items == null || items.isEmpty()) return text(cs, y, "-");
        for (PayrollLineItem it : items) {
            String name = (it.getComponentName() != null && !it.getComponentName().isBlank())
                    ? it.getComponentName()
                    : it.getComponentCode();
            y = text(cs, y, name + " : " + money(it.getAmount()));
            if (y < 80) break;
        }
        return y;
    }

    private String money(Double v) {
        return v == null ? "0.00" : String.format("%.2f", v);
    }

    private com.kh.meditrack.payslip.api.generated.model.LineItem toApi(PayrollLineItem li) {
        com.kh.meditrack.payslip.api.generated.model.LineItem a =
                new com.kh.meditrack.payslip.api.generated.model.LineItem();

        a.setComponentType(com.kh.meditrack.payslip.api.generated.model.LineItem.ComponentTypeEnum.fromValue(li.getComponentType()));
        a.setComponentCode(li.getComponentCode());
        a.setComponentName(li.getComponentName());
        a.setAmount(li.getAmount());
        return a;
    }
}
