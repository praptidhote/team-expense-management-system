package com.expensemanagement.util;

import com.expensemanagement.dto.response.ExpenseResponse;
import com.expensemanagement.entity.Expense;

public final class ExpenseMapper {

    private ExpenseMapper() {
    }

    public static ExpenseResponse toResponse(Expense e) {
        if (e == null) {
            return null;
        }
        return ExpenseResponse.builder()
                .id(e.getId())
                .userId(e.getUser() != null ? e.getUser().getId() : null)
                .submitterName(e.getUser() != null ? e.getUser().getFullName() : null)
                .submitterEmail(e.getUser() != null ? e.getUser().getEmail() : null)
                .categoryId(e.getCategory() != null ? e.getCategory().getId() : null)
                .categoryName(e.getCategory() != null ? e.getCategory().getName() : null)
                .title(e.getTitle())
                .description(e.getDescription())
                .amount(e.getAmount())
                .currency(e.getCurrency())
                .expenseDate(e.getExpenseDate())
                .paymentMethod(e.getPaymentMethod())
                .status(e.getStatus())
                .receiptUrl(e.getReceiptUrl())
                .receiptOriginalName(e.getReceiptOriginalName())
                .receiptContentType(e.getReceiptContentType())
                .receiptSizeBytes(e.getReceiptSizeBytes())
                .notes(e.getNotes())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
