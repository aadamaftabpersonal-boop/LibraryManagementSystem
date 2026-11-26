package com.lms;

import com.lms.cli.CommandLoop;
import com.lms.service.Library;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs every src/test/resources/scripts/NAME-input.txt through the real command loop
 * and checks the output line by line against NAME-expected.txt.
 */
class ScriptTest {

    private static final Path SCRIPTS = Path.of("src", "test", "resources", "scripts");

    static Stream<String> scriptNames() throws IOException {
        try (Stream<Path> files = Files.list(SCRIPTS)) {
            List<String> names = files
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith("-input.txt"))
                    .map(name -> name.substring(0, name.length() - "-input.txt".length()))
                    .sorted()
                    .toList();
            return names.stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("scriptNames")
    void scriptOutputMatchesExpected(String name) throws IOException {
        String input = Files.readString(SCRIPTS.resolve(name + "-input.txt"));
        List<String> expected = Files.readAllLines(SCRIPTS.resolve(name + "-expected.txt"));

        assertThat(run(input)).containsExactlyElementsOf(expected);
    }

    private static List<String> run(String input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new CommandLoop(Main.buildRegistry(new Library()))
                .run(new BufferedReader(new StringReader(input)), out);
        return bytes.toString(StandardCharsets.UTF_8).lines().toList();
    }
}
