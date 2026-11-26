package com.lms.cli.command;

import com.lms.cli.Command;
import com.lms.cli.ReportFormatter;
import com.lms.service.Library;

import java.util.List;

public class LoansCommand implements Command {

    private final Library library;

    public LoansCommand(Library library) {
        this.library = library;
    }

    @Override
    public List<String> execute(String[] args) {
        List<String> rows = library.loansOf(args[0]).stream()
                .map(loan -> loan.getItem().getId() + "|" + loan.getItem().getTitle() + "|" + loan.getDueDay())
                .toList();
        return ReportFormatter.rowsOrNone(rows);
    }
}
