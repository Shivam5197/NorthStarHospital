package com.hospital.management.radiology.service;

import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.radiology.entity.RadiologyReport;
import com.hospital.management.radiology.entity.RadiologyRequest;
import com.hospital.management.radiology.repository.RadiologyReportRepository;
import com.hospital.management.radiology.repository.RadiologyRequestRepository;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RadiologyService {
    private static final Map<RadiologyRequest.Modality, BigDecimal> FEES = Map.of(
            RadiologyRequest.Modality.XRAY, new BigDecimal("800"),
            RadiologyRequest.Modality.ULTRASOUND, new BigDecimal("1500"),
            RadiologyRequest.Modality.CT, new BigDecimal("4500"),
            RadiologyRequest.Modality.MRI, new BigDecimal("7500")
    );

    private final RadiologyRequestRepository requestRepository;
    private final RadiologyReportRepository reportRepository;
    private final com.hospital.management.billing.service.BillingService billingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional
    public RadiologyReport report(Long requestId, String findings, String impression) {
        RadiologyRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> BusinessException.notFound("Imaging request not found."));
        if (request.getStatus() == RadiologyRequest.Status.REPORTED) {
            throw BusinessException.conflict("A report already exists for this study.");
        }
        if (findings == null || findings.isBlank() || impression == null || impression.isBlank()) {
            throw BusinessException.badRequest("Findings and impression are required.");
        }
        RadiologyReport report = new RadiologyReport();
        report.setRequest(request);
        report.setFindings(findings.trim());
        report.setImpression(impression.trim());
        report.setRadiologistName(currentUser.requireUser().fullName());
        RadiologyReport saved = reportRepository.save(report);
        request.setStatus(RadiologyRequest.Status.REPORTED);
        billingService.addCharge(request.getPatient(), null, "RADIOLOGY",
                request.getModality() + " · " + request.getBodyPart(), 1, FEES.get(request.getModality()));
        notificationService.notify(request.getPatient().getUser(), "RADIOLOGY", "Imaging report ready",
                request.getRequestCode() + " has been reported.");
        if (request.getDoctor() != null) {
            notificationService.notify(request.getDoctor().getUser(), "RADIOLOGY", "Imaging report ready",
                    request.getPatient().fullName() + " · " + request.getRequestCode());
        }
        auditService.record("IMAGING_REPORTED", "RadiologyRequest", request.getRequestCode(), "");
        return saved;
    }
}
