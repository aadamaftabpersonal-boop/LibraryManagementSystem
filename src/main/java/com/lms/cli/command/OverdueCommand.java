package com.lms.cli.command;

import com.lms.cli.Command;
import com.lms.cli.ReportFormatter;
import com.lms.service.Library;

import java.util.List;

public class OverdueCommand implements Command {

    private final Library library;

    public OverdueCommand(Library library) {
        this.library = library;
    }

    @Override
    public List<String> execute(String[] args) {
        int today = library.today();
        List<String> rows = library.overdueLoans().stream()
                .map(loan -> loan.getItem().getId() + "|" + loan.getMember().getId() + "|"
                        + loan.daysLate(today) + "|" + loan.fineAsOf(today))
                .toList();
        return ReportFormatter.rowsOrNone(rows);
    }
}
