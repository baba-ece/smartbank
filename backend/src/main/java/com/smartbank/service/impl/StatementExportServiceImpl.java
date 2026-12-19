package com.smartbank.service.impl;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartbank.entity.Account;
import com.smartbank.entity.Transaction;
import com.smartbank.enums.TransactionType;
import com.smartbank.repository.TransactionRepository;
import com.smartbank.service.AccountService;
import com.smartbank.service.StatementExportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class StatementExportServiceImpl implements StatementExportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final AccountService accountService;
    private final TransactionRepository transactionRepository;

    public StatementExportServiceImpl(AccountService accountService, TransactionRepository transactionRepository) {
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportCsv(Long userId, TransactionType type, String txnRef, LocalDate startDate, LocalDate endDate) {
        Account account = accountService.getPrimaryAccountByUserId(userId);
        List<Transaction> txns = fetchTransactions(account.getId(), type, txnRef, startDate, endDate);

        StringBuilder sb = new StringBuilder();
        sb.append("Transaction Ref,Date,Type,Direction,Amount (INR),Balance After (INR),Counterparty,Channel,Status,Remarks\n");
        for (Transaction t : txns) {
            sb.append(escapeCsv(t.getTransactionRef())).append(',')
                    .append(escapeCsv(t.getCreatedAt().format(FMT))).append(',')
                    .append(escapeCsv(t.getTransactionType().name())).append(',')
                    .append(escapeCsv(t.getDirection().name())).append(',')
                    .append(t.getAmount()).append(',')
                    .append(t.getBalanceAfter()).append(',')
                    .append(escapeCsv(t.getCounterpartyAccountNumber() != null ? t.getCounterpartyAccountNumber() : "-")).append(',')
                    .append(escapeCsv(t.getChannel().name())).append(',')
                    .append(escapeCsv(t.getStatus().name())).append(',')
                    .append(escapeCsv(t.getRemarks() != null ? t.getRemarks() : ""))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportPdf(Long userId, TransactionType type, String txnRef, LocalDate startDate, LocalDate endDate) {
        Account account = accountService.getPrimaryAccountByUserId(userId);
        List<Transaction> txns = fetchTransactions(account.getId(), type, txnRef, startDate, endDate);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 32, 28);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(11, 60, 138));
        Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);

        doc.add(new Paragraph("SmartBank Digital Banking - Account Statement", titleFont));
        doc.add(new Paragraph("Account Holder: " + account.getCustomer().getFullName()
                + "   |   Account No: " + account.getAccountNumber()
                + "   |   Type: " + account.getAccountType()
                + "   |   Current Balance: INR " + account.getBalance(), metaFont));
        doc.add(new Paragraph("Generated On: " + LocalDateTime.now().format(FMT), metaFont));
        doc.add(Chunk.NEWLINE);

        PdfPTable table = new PdfPTable(new float[]{2.4f, 2.1f, 1.5f, 1.0f, 1.3f, 1.4f, 1.0f, 2.5f});
        table.setWidthPercentage(100);

        String[] headers = {"Transaction Ref", "Date & Time", "Type", "Dr/Cr", "Amount", "Balance After", "Channel", "Remarks"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(new Color(11, 60, 138));
            cell.setPadding(6);
            table.addCell(cell);
        }

        for (Transaction t : txns) {
            addCell(table, t.getTransactionRef(), cellFont);
            addCell(table, t.getCreatedAt().format(FMT), cellFont);
            addCell(table, t.getTransactionType().name(), cellFont);
            addCell(table, t.getDirection().name(), cellFont);
            addCell(table, "INR " + t.getAmount(), cellFont);
            addCell(table, "INR " + t.getBalanceAfter(), cellFont);
            addCell(table, t.getChannel().name(), cellFont);
            addCell(table, t.getRemarks() != null ? t.getRemarks() : "-", cellFont);
        }

        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    private List<Transaction> fetchTransactions(Long accountId, TransactionType type, String txnRef, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime end = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        return transactionRepository.findAllForExport(accountId, type, txnRef != null ? txnRef.trim() : null, start, end);
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
