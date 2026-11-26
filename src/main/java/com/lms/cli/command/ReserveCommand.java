package com.lms.cli.command;

import com.lms.cli.Command;
import com.lms.service.Library;

import java.util.List;

public class ReserveCommand implements Command {

    private final Library library;

    public ReserveCommand(Library library) {
        this.library = library;
    }

    @Override
    public List<String> execute(String[] args) {
        library.reserve(args[0], args[1]);
        return List.of("OK reserved");
    }
}
