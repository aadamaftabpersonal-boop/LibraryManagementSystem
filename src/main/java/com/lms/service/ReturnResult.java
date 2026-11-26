package com.lms.service;

import com.lms.domain.loan.Loan;

import java.util.Optional;

/** What happened on a return: the fine, and the new loan if the item went to a waiting member. */
public record ReturnResult(int fine, Optional<Loan> issued) {
}
