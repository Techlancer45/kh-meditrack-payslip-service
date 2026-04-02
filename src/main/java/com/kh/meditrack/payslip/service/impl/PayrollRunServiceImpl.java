package com.kh.meditrack.payslip.service.impl;

import com.kh.meditrack.payslip.api.generated.model.*;
import com.kh.meditrack.payslip.domain.*;
import com.kh.meditrack.payslip.repository.*;
import com.kh.meditrack.payslip.service.PayrollRunService;
import java.io.InputStreamReader;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PayrollRunServiceImpl implements PayrollRunService {

    private static final Pattern PERIOD = Pattern.compile("^\\d{4}-\\d{2}$");

    private final PayrollRunRepository payrollRunRepo;
    private final EmployeePayrollRepository employeePayrollRepo;

    @Override
    public PayrollRunResponse create(PayrollRunCreateRequest req) {
        if (req.getPeriod() == null || !PERIOD.matcher(req.getPeriod()).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be YYYY-MM");
        }
        payrollRunRepo.findByPeriod(req.getPeriod()).ifPresent(x -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payroll run exists for period");
        });

        PayrollRun pr = new PayrollRun();
        pr.setPeriod(req.getPeriod());
        pr.setStatus("DRAFT");
        pr.setCreatedAt(Instant.now());
        pr.setUpdatedAt(Instant.now());
        pr = payrollRunRepo.save(pr);

        return toResponse(pr);
    }

    @Override
    public PayrollRunListResponse list() {
        PayrollRunListResponse r = new PayrollRunListResponse();
        r.setItems(payrollRunRepo.findAll().stream().map(this::toResponse).toList());
        return r;
    }

    @Override
    public UploadResultResponse uploadCsv(String id, MultipartFile file) {
        PayrollRun pr = payrollRunRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found"));

        if ("PUBLISHED".equals(pr.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Already published");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV file required");
        }

        Map<String, List<PayrollLineItem>> earn = new HashMap<>();
        Map<String, List<PayrollLineItem>> ded = new HashMap<>();

        long rows = 0;

        try (var reader = new InputStreamReader(file.getInputStream())) {
            for (CSVRecord r : CSVFormat.DEFAULT.withFirstRecordAsHeader().parse(reader)) {
                rows++;

                String period = r.get("period");
                if (!pr.getPeriod().equals(period)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV period mismatch");
                }

                String empId = r.get("employeeId");

                PayrollLineItem li = new PayrollLineItem();
                li.setComponentType(r.get("componentType").toUpperCase());
                li.setComponentCode(r.get("componentCode"));
                li.setComponentName(r.get("componentName"));
                li.setAmount(Double.valueOf(r.get("amount")));

                if ("EARNING".equalsIgnoreCase(li.getComponentType())) {
                    earn.computeIfAbsent(empId, k -> new ArrayList<>()).add(li);
                } else {
                    ded.computeIfAbsent(empId, k -> new ArrayList<>()).add(li);
                }
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV parse error: " + e.getMessage(), e);
        }

        Set<String> employeeIds = new HashSet<>();
        employeeIds.addAll(earn.keySet());
        employeeIds.addAll(ded.keySet());

        for (String empId : employeeIds) {
            List<PayrollLineItem> e = earn.getOrDefault(empId, List.of());
            List<PayrollLineItem> d = ded.getOrDefault(empId, List.of());

            double gross = e.stream().mapToDouble(x -> x.getAmount() == null ? 0d : x.getAmount()).sum();
            double totalDed = d.stream().mapToDouble(x -> x.getAmount() == null ? 0d : x.getAmount()).sum();
            double net = gross - totalDed;

            EmployeePayroll ep = employeePayrollRepo.findByEmployeeIdAndPeriod(empId, pr.getPeriod())
                    .orElseGet(EmployeePayroll::new);

            ep.setEmployeeId(empId);
            ep.setPeriod(pr.getPeriod());
            ep.setPayrollRunId(pr.getId());
            ep.setEarnings(new ArrayList<>(e));
            ep.setDeductions(new ArrayList<>(d));
            ep.setGrossEarnings(gross);
            ep.setTotalDeductions(totalDed);
            ep.setNetPay(net);
            ep.setUpdatedAt(Instant.now());
            if (ep.getCreatedAt() == null) ep.setCreatedAt(Instant.now());

            employeePayrollRepo.save(ep);
        }

        pr.setUploadedAt(Instant.now());
        pr.setUpdatedAt(Instant.now());
        payrollRunRepo.save(pr);

        UploadResultResponse ur = new UploadResultResponse();
        ur.setPayrollRunId(pr.getId());
        ur.setPeriod(pr.getPeriod());
        ur.setRowsProcessed(rows);
        ur.setEmployeesAffected((long) employeeIds.size());
        return ur;
    }

    @Override
    public PayrollRunResponse publish(String id) {
        PayrollRun pr = payrollRunRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found"));

        pr.setStatus("PUBLISHED");
        pr.setPublishedAt(Instant.now());
        pr.setUpdatedAt(Instant.now());
        pr = payrollRunRepo.save(pr);

        return toResponse(pr);
    }

    private PayrollRunResponse toResponse(PayrollRun pr) {
        PayrollRunResponse r = new PayrollRunResponse();
        r.setId(pr.getId());
        r.setPeriod(pr.getPeriod());
        r.setStatus(pr.getStatus() != null ? PayrollRunStatus.fromValue(pr.getStatus()) : null);
        r.setUploadedAt(pr.getUploadedAt() != null ? pr.getUploadedAt().atOffset(java.time.ZoneOffset.UTC) : null);
        r.setPublishedAt(pr.getPublishedAt() != null ? pr.getPublishedAt().atOffset(java.time.ZoneOffset.UTC) : null);
        return r;
    }
}
