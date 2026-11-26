# Library Management System

A command-driven library system in Java 21 for the Java capstone project. It reads one command per line
from standard input, prints the result of each one, and keeps simulated time (day 0 onwards, moved only by `ADVANCE`).

## Run

```bash
mvn -q compile
java -cp target/classes com.lms.Main < src/test/resources/scripts/sample-input.txt
```

Compare with the expected output:

```bash
java -cp target/classes com.lms.Main < src/test/resources/scripts/sample-input.txt > out.txt
diff out.txt src/test/resources/scripts/sample-expected.txt
```

## Test

```bash
mvn test              # unit tests + every script in src/test/resources/scripts (ScriptTest)
bash run-scripts.sh   # runs each script through the real program and diffs it
```

Coverage report: `target/site/jacoco/index.html` after `mvn test`.

## Commands

| Command | Output |
|---|---|
| `ADD_BOOK\|id\|title\|author`, `ADD_MAGAZINE\|id\|title\|issue`, `ADD_REFERENCE\|id\|title\|author`, `ADD_MEMBER\|id\|name\|STUDENT/STAFF/FACULTY` | `OK` |
| `BORROW\|memberId\|itemId` | `OK due on day N` |
| `RETURN\|itemId` | `OK fine N` (plus `, issued to M due on day D` when a reservation is waiting) |
| `ADVANCE\|days` | `OK today is day N` |
| `SEARCH\|text` | `id\|TYPE\|title`, by title |
| `LOANS\|memberId` | `itemId\|title\|dueDay`, by due day then item ID |
| `OVERDUE` | `itemId\|memberId\|daysLate\|fine`, most days late first then item ID |
| `INVENTORY` | `itemId\|TYPE\|status`, by item ID |
| `RESERVE\|memberId\|itemId` (bonus) | `OK reserved` |

Empty reports print `NONE`. Every failure prints `ERROR <message>` and the program continues.

## Design

- `LibraryItem` (abstract) → `Book`, `Magazine`, `ReferenceBook`; only `Book` and `Magazine` implement `Borrowable`.
- `Member` (abstract) → `Student`, `Staff`, `Faculty`; each knows its own limit and loan period.
- `Loan` owns the due day, days late and fine.
- `Library` is a **Facade** over `Catalog`, `MemberRegistry`, `LoanRegistry`, `SimulatedClock` and `ReservationQueue`.
- Each command is a class implementing `Command` (**Command pattern**), registered by name in `Main`.
- `MemberFactory` (**Factory**) turns `STUDENT` / `STAFF` / `FACULTY` into the right subclass.
- All errors extend `LibraryException`; they are thrown where each rule lives and caught once, in `CommandLoop`.

Full notes: [docs/design.md](docs/design.md). Class diagram: [docs/uml/class-diagram.pdf](docs/uml/class-diagram.pdf).

## Project layout

```
src/main/java/com/lms/
  Main.java                 wiring: builds the command registry and runs the loop
  cli/                      CommandLoop, CommandRegistry, Command, ReportFormatter
  cli/command/              one class per command
  domain/item|member|loan   the model
  domain/exception          LibraryException and its subclasses
  service/                  Library facade and its collaborators
src/test/java/com/lms/      unit tests + ScriptTest
src/test/resources/scripts  NAME-input.txt / NAME-expected.txt pairs
```
