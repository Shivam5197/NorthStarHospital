package com.hospital.management.reports;

import com.hospital.management.billing.entity.Invoice;
import com.hospital.management.billing.entity.InvoiceItem;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.entity.LabResult;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.payment.entity.Payment;
import com.hospital.management.prescription.entity.Prescription;
import com.hospital.management.prescription.entity.PrescriptionItem;
import com.hospital.management.admission.entity.Admission;
import com.hospital.management.radiology.entity.RadiologyReport;
import com.hospital.management.radiology.entity.RadiologyRequest;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class DocumentService {
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 11);

    public byte[] prescription(Prescription prescription) {
        return pdf(document -> {
            heading(document, "Prescription " + prescription.getPrescriptionCode());
            document.add(new Paragraph("Patient: " + prescription.getPatient().fullName()
                    + " (" + prescription.getPatient().getPatientCode() + ")", BODY));
            document.add(new Paragraph("Doctor: " + prescription.getDoctor().getUser().fullName()
                    + " · " + prescription.getDoctor().getSpecialization(), BODY));
            document.add(new Paragraph(" "));
            PdfPTable table = new PdfPTable(new float[]{3, 2, 2, 1, 3});
            for (String header : List.of("Medicine", "Dosage", "Frequency", "Days", "Instructions")) {
                table.addCell(header);
            }
            for (PrescriptionItem item : prescription.getItems()) {
                table.addCell(item.getMedicineName());
                table.addCell(item.getDosage());
                table.addCell(item.getFrequency());
                table.addCell(String.valueOf(item.getDurationDays()));
                table.addCell(item.getInstructions() == null ? "" : item.getInstructions());
            }
            document.add(table);
            if (prescription.getNotes() != null) {
                document.add(new Paragraph("Notes: " + prescription.getNotes(), BODY));
            }
        });
    }

    public byte[] invoice(Invoice invoice, List<Payment> payments) {
        return pdf(document -> {
            heading(document, "Invoice " + invoice.getInvoiceCode());
            document.add(new Paragraph("Patient: " + invoice.getPatient().fullName()
                    + " (" + invoice.getPatient().getPatientCode() + ")", BODY));
            document.add(new Paragraph("Status: " + invoice.getStatus(), BODY));
            document.add(new Paragraph(" "));
            PdfPTable table = new PdfPTable(new float[]{2, 4, 1, 2, 2});
            for (String header : List.of("Category", "Description", "Qty", "Rate", "Amount")) {
                table.addCell(header);
            }
            for (InvoiceItem item : invoice.getItems()) {
                table.addCell(item.getCategory());
                table.addCell(item.getDescription());
                table.addCell(String.valueOf(item.getQuantity()));
                table.addCell(item.getUnitPrice().toPlainString());
                table.addCell(item.getAmount().toPlainString());
            }
            document.add(table);
            document.add(new Paragraph("Subtotal ₹" + invoice.getSubtotal(), BODY));
            document.add(new Paragraph("Tax ₹" + invoice.getTaxAmount(), BODY));
            document.add(new Paragraph("Total ₹" + invoice.getTotalAmount(), BODY));
            document.add(new Paragraph("Patient payable ₹" + invoice.getPatientPayable(), BODY));
            document.add(new Paragraph("Insurance payable ₹" + invoice.getInsurancePayable(), BODY));
            for (Payment payment : payments) {
                document.add(new Paragraph("Payment " + payment.getPaymentCode() + " " + payment.getStatus()
                        + " ₹" + payment.getAmount(), BODY));
            }
        });
    }

    public byte[] labReport(LabRequest request, LabResult result) {
        return pdf(document -> {
            heading(document, "Laboratory report " + request.getRequestCode());
            document.add(new Paragraph("Patient: " + request.getPatient().fullName(), BODY));
            document.add(new Paragraph("Test: " + request.getTest().getName() + " (" + request.getTest().getCategory() + ")", BODY));
            document.add(new Paragraph("Reference: " + safe(request.getTest().getReferenceRange()), BODY));
            document.add(new Paragraph("Result: " + (result == null ? "Pending" : result.getResultValue()), BODY));
            if (result != null) {
                document.add(new Paragraph("Remarks: " + safe(result.getRemarks()), BODY));
                document.add(new Paragraph("Reported by: " + safe(result.getReportedBy()), BODY));
            }
        });
    }

    public byte[] radiology(RadiologyRequest request, RadiologyReport report) {
        return pdf(document -> {
            heading(document, "Imaging report " + request.getRequestCode());
            document.add(new Paragraph("Patient: " + request.getPatient().fullName(), BODY));
            document.add(new Paragraph("Study: " + request.getModality() + " · " + request.getBodyPart(), BODY));
            document.add(new Paragraph("Clinical notes: " + safe(request.getClinicalNotes()), BODY));
            if (report == null) {
                document.add(new Paragraph("Report: pending", BODY));
            } else {
                document.add(new Paragraph("Findings: " + report.getFindings(), BODY));
                document.add(new Paragraph("Impression: " + report.getImpression(), BODY));
                document.add(new Paragraph("Radiologist: " + report.getRadiologistName(), BODY));
            }
        });
    }

    public byte[] discharge(Admission admission) {
        return pdf(document -> {
            heading(document, "Discharge summary " + admission.getAdmissionCode());
            document.add(new Paragraph("Patient: " + admission.getPatient().fullName()
                    + " (" + admission.getPatient().getPatientCode() + ")", BODY));
            document.add(new Paragraph("Ward: " + admission.getWard().getName() + " · bed " + admission.getBed().getBedNumber(), BODY));
            document.add(new Paragraph("Diagnosis: " + safe(admission.getDiagnosis()), BODY));
            document.add(new Paragraph("Status: " + admission.getStatus(), BODY));
            document.add(new Paragraph("Summary: " + safe(admission.getDischargeSummary()), BODY));
        });
    }

    public byte[] patientsCsv(List<Patient> patients) {
        StringBuilder csv = new StringBuilder("patient_code,name,gender,phone,blood_group,status\n");
        for (Patient patient : patients) {
            csv.append(patient.getPatientCode()).append(',')
                    .append(escape(patient.fullName())).append(',')
                    .append(patient.getGender()).append(',')
                    .append(safe(patient.getPhone())).append(',')
                    .append(safe(patient.getBloodGroup())).append(',')
                    .append(patient.getStatus()).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] pdf(PdfBody body) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            document.add(new Paragraph("Northstar Multi-Speciality Hospital, Sonipat", BODY));
            document.add(new Paragraph(" "));
            body.write(document);
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not build PDF", ex);
        }
    }

    private void heading(Document document, String text) throws Exception {
        document.add(new Paragraph(text, TITLE));
        document.add(new Paragraph(" "));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String escape(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @FunctionalInterface
    private interface PdfBody {
        void write(Document document) throws Exception;
    }
}
