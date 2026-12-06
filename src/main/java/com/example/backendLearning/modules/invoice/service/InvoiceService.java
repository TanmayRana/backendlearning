package com.example.backendLearning.modules.invoice.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.invoice.dto.InvoiceRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceResponse;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface InvoiceService {

    InvoiceResponse createInvoice(InvoiceRequest request);

    InvoiceResponse getInvoiceById(Long id);

    PageResponse<InvoiceResponse> getAllInvoicesPaged(
            String search,
            String invoiceNumber,
            Long customerId,
            InvoiceStatus status,
            LocalDate dueFrom,
            LocalDate dueTo,
            Pageable pageable);

    SliceResponse<InvoiceResponse> getAllInvoicesSliced(Pageable pageable);

    CursorResponse<InvoiceResponse> getAllInvoicesByCursor(Long cursorId, int limit);

    InvoiceResponse updateStatus(Long id, InvoiceStatus status);

    void deleteInvoice(Long id);
}
