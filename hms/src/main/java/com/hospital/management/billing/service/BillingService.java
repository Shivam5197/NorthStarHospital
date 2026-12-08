package com.hospital.management.billing.service;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.billing.entity.Invoice;
import com.hospital.management.billing.entity.InvoiceItem;
import com.hospital.management.billing.repository.InvoiceRepository;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.Money;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.payment.entity.Payment;
import com.hospital.management.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BillingService {
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CodeGenerator codeGenerator;
    private final AuditService auditService;

    @Transactional
    public Invoice addCharge(Patient patient, Admission admission, String category, String description,
                             int quantity, BigDecimal unitPrice) {
        if (quantity < 1) {
            throw BusinessException.badRequest("Quantity must be at least 1.");
        }
        Invoice invoice = openInvoice(patient, admission);
        InvoiceItem item = new InvoiceItem();
        item.setInvoice(invoice);
        item.setCategory(category);
        item.setDescription(description);
        item.setQuantity(quantity);
        item.setUnitPrice(Money.scale(unitPrice));
        item.setAmount(Money.multiply(unitPrice, quantity));
        invoice.getItems().add(item);
        recalculate(invoice);
        Invoice saved = invoiceRepository.save(invoice);
        auditService.record("CHARGE_ADDED", "Invoice", saved.getInvoiceCode(), description);
        return saved;
    }

    @Transactional
    public Invoice issueManual(Patient patient, String category, String description, int quantity, BigDecimal unitPrice) {
        return addCharge(patient, null, category, description, quantity, unitPrice);
    }

    @Transactional(readOnly = true)
    public Invoice get(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Invoice not found."));
    }

    public BigDecimal amountPaid(Invoice invoice) {
        return paymentRepository.findByInvoiceIdOrderByCreatedAtDesc(invoice.getId()).stream()
                .filter(payment -> payment.getStatus() == Payment.Status.SUCCESS)
                .map(Payment::getAmount)
                .reduce(Money.ZERO, BigDecimal::add);
    }

    public BigDecimal balance(Invoice invoice) {
        BigDecimal due = invoice.getPatientPayable().subtract(amountPaid(invoice));
        return due.signum() < 0 ? Money.ZERO : Money.scale(due);
    }

    @Transactional
    public void refreshStatus(Invoice invoice) {
        BigDecimal paid = amountPaid(invoice);
        if (invoice.getStatus() == Invoice.Status.CANCELLED) {
            return;
        }
        if (paid.compareTo(invoice.getPatientPayable()) >= 0 && invoice.getPatientPayable().signum() >= 0) {
            invoice.setStatus(Invoice.Status.PAID);
        } else if (paid.signum() > 0) {
            invoice.setStatus(Invoice.Status.PARTIALLY_PAID);
        } else {
            invoice.setStatus(Invoice.Status.ISSUED);
        }
    }

    @Transactional
    public void setInsuranceShare(Invoice invoice, BigDecimal insuranceAmount) {
        invoice.setInsurancePayable(Money.scale(insuranceAmount));
        recalculate(invoice);
    }

    private Invoice openInvoice(Patient patient, Admission admission) {
        List<Invoice> existing = invoiceRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId());
        for (Invoice invoice : existing) {
            if (EnumSet.of(Invoice.Status.ISSUED, Invoice.Status.PARTIALLY_PAID).contains(invoice.getStatus())) {
                return invoice;
            }
        }
        Invoice invoice = new Invoice();
        invoice.setInvoiceCode(codeGenerator.next("INV"));
        invoice.setPatient(patient);
        invoice.setAdmission(admission);
        invoice.setStatus(Invoice.Status.ISSUED);
        invoice.setSubtotal(Money.ZERO);
        invoice.setTaxAmount(Money.ZERO);
        invoice.setTotalAmount(Money.ZERO);
        invoice.setPatientPayable(Money.ZERO);
        invoice.setInsurancePayable(Money.ZERO);
        return invoiceRepository.save(invoice);
    }

    private void recalculate(Invoice invoice) {
        BigDecimal subtotal = invoice.getItems().stream()
                .map(InvoiceItem::getAmount)
                .reduce(Money.ZERO, BigDecimal::add);
        BigDecimal tax = Money.scale(subtotal.multiply(Money.TAX));
        BigDecimal total = Money.scale(subtotal.add(tax));
        BigDecimal insurance = invoice.getInsurancePayable() == null ? Money.ZERO : Money.scale(invoice.getInsurancePayable());
        if (insurance.compareTo(total) > 0) {
            insurance = total;
        }
        invoice.setSubtotal(Money.scale(subtotal));
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(total);
        invoice.setInsurancePayable(insurance);
        invoice.setPatientPayable(Money.scale(total.subtract(insurance)));
    }
}
