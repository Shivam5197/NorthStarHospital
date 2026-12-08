package com.hospital.management.laboratory.service;

import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.entity.LabResult;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabResultRepository;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LaboratoryService {
    private final LabRequestRepository labRequestRepository;
    private final LabResultRepository labResultRepository;
    private final BillingService billingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional
    public LabRequest accept(Long id) {
        LabRequest request = get(id);
        if (request.getStatus() != LabRequest.Status.REQUESTED) {
            throw BusinessException.badRequest("Only a new request can be accepted.");
        }
        request.setStatus(LabRequest.Status.ACCEPTED);
        auditService.record("LAB_ACCEPTED", "LabRequest", request.getRequestCode(), "");
        return request;
    }

    @Transactional
    public LabResult submitResult(Long id, String value, String remarks) {
        LabRequest request = get(id);
        if (request.getStatus() == LabRequest.Status.COMPLETED || request.getStatus() == LabRequest.Status.CANCELLED) {
            throw BusinessException.badRequest("This investigation is already closed.");
        }
        if (value == null || value.isBlank()) {
            throw BusinessException.badRequest("Enter a result value.");
        }
        if (labResultRepository.findByRequestId(id).isPresent()) {
            throw BusinessException.conflict("A result is already filed for this request.");
        }
        LabResult result = new LabResult();
        result.setRequest(request);
        result.setResultValue(value.trim());
        result.setRemarks(remarks);
        result.setReportedBy(currentUser.requireUser().fullName());
        result.setReportedAt(HospitalClock.now());
        LabResult saved = labResultRepository.save(result);
        request.setStatus(LabRequest.Status.COMPLETED);
        billingService.addCharge(request.getPatient(), null, "LABORATORY",
                request.getTest().getName(), 1, request.getTest().getPrice());
        notificationService.notify(request.getPatient().getUser(), "LAB", "Laboratory report ready",
                request.getTest().getName() + " (" + request.getRequestCode() + ") is available.");
        if (request.getDoctor() != null) {
            notificationService.notify(request.getDoctor().getUser(), "LAB", "Lab result filed",
                    request.getPatient().fullName() + " · " + request.getTest().getName());
        }
        auditService.record("LAB_RESULTED", "LabRequest", request.getRequestCode(), value.trim());
        return saved;
    }

    public LabRequest get(Long id) {
        return labRequestRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Laboratory request not found."));
    }
}
