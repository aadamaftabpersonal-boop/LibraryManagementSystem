package com.lms.cli.command;

import com.lms.cli.Command;
import com.lms.domain.loan.Loan;
import com.lms.service.Library;
import com.lms.service.ReturnResult;

import java.util.List;

public class ReturnCommand implements Command {

    private final Library library;

    public ReturnCommand(Library library) {
        this.library = library;
    }

    @Override
    public List<String> execute(String[] args) {
        ReturnResult result = library.returnItem(args[0]);
        String line = "OK fine " + result.fine();
        if (result.issued().isPresent()) {
            Loan loan = result.issued().get();
            line += ", issued to " + loan.getMember().getId() + " due on day " + loan.getDueDay();
        }
        return List.of(line);
    }
}