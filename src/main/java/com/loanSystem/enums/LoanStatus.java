package com.loanSystem.enums;

/**
 * Updated Loan Lifecycle Statuses as per the consistency refactor.
 * 
 * 1. Borrower creates custom loan -> PENDING_ANALYST
 * 2. Analyst approves -> APPROVED_BY_ANALYST
 * 3. Analyst rejects -> REJECTED_BY_ANALYST
 * 4. Lender funds/approves -> FUNDED_BY_LENDER
 * 5. Full repayment -> COMPLETED
 * 
 * Pre-offered Loop:
 * 1. Lender creates offer -> PRE_OFFER_CREATED
 * 2. Borrower accepts -> OFFER_ACCEPTED
 * 3. Lender finalizes/funds -> FUNDED_BY_LENDER
 */
public enum LoanStatus {
    PENDING_ANALYST,
    VISIBLE_TO_LENDER,
    REJECTED_BY_ANALYST,
    ACTIVE,
    COMPLETED,
    PRE_OFFER_CREATED,
    OFFER_ACCEPTED
}
