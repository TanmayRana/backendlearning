package com.example.backendLearning.modules.invoice.controller;

import com.example.backendLearning.common.api.ApiResponse;
import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.invoice.dto.InvoiceRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceResponse;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoice Management", description = "REST APIs for invoice generation, item calculations, and lifecycle tracking")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping
    @Operation(summary = "Create invoice", description = "Generates a new invoice with line items, calculating subtotals, tax, and total")
    public ResponseEntity<ApiResponse<InvoiceResponse>> createInvoice(
            @Valid @RequestBody InvoiceRequest request) {
        InvoiceResponse response = invoiceService.createInvoice(request);
        return new ResponseEntity<>(ApiResponse.created("Invoice created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice by ID", description = "Fetches complete invoice details including line items and customer information")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoiceById(@PathVariable Long id) {
        InvoiceResponse response = invoiceService.getInvoiceById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get all invoices (Offset Pagination)", description = "Searches invoices with universal search, invoice number, customer, status, and due date filters")
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> getAllInvoicesPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String invoiceNumber,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {

        PageResponse<InvoiceResponse> response = invoiceService.getAllInvoicesPaged(
                search, invoiceNumber, customerId, status, dueFrom, dueTo, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/sliced")
    @Operation(summary = "Get all invoices (Slice Pagination)", description = "Fetches sliced invoices without count overhead")
    public ResponseEntity<ApiResponse<SliceResponse<InvoiceResponse>>> getAllInvoicesSliced(
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {

        SliceResponse<InvoiceResponse> response = invoiceService.getAllInvoicesSliced(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/cursor")
    @Operation(summary = "Get all invoices (Cursor Pagination)", description = "Keyset cursor-based pagination for high-volume invoice streams")
    public ResponseEntity<ApiResponse<CursorResponse<InvoiceResponse>>> getAllInvoicesByCursor(
            @RequestParam(required = false) Long cursorId,
            @RequestParam(defaultValue = "10") int limit) {

        CursorResponse<InvoiceResponse> response = invoiceService.getAllInvoicesByCursor(cursorId, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update invoice status", description = "Updates invoice lifecycle status (DRAFT, ISSUED, PAID, CANCELLED)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> updateStatus(
            @PathVariable Long id,
            @RequestParam InvoiceStatus status) {

        InvoiceResponse response = invoiceService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Invoice status updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete invoice", description = "Deletes an invoice and cascades to line items")
    public ResponseEntity<ApiResponse<Void>> deleteInvoice(@PathVariable Long id) {
        invoiceService.deleteInvoice(id);
        return ResponseEntity.ok(ApiResponse.noContent("Invoice deleted successfully"));
    }
}
