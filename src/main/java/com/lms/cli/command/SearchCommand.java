package com.lms.cli.command;

import com.lms.cli.Command;
import com.lms.cli.ReportFormatter;
import com.lms.service.Library;

import java.util.List;

public class SearchCommand implements Command {

    private final Library library;

    public SearchCommand(Library library) {
        this.library = library;
    }

    @Override
    public List<String> execute(String[] args) {
        List<String> rows = library.search(args[0]).stream()
                .map(item -> item.getId() + "|" + item.getType() + "|" + item.getTitle())
                .toList();
        return ReportFormatter.rowsOrNone(rows);
    }
}
