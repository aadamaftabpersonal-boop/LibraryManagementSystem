# Viva preparation

The viva has three parts: run a script given on the spot, walk through the design, make a small change live.

## 1. Run a script

```bash
cd ~/JavaCapstone
mvn -q compile
java -cp target/classes com.lms.Main < their-script.txt
```

With an expected file: `java -cp target/classes com.lms.Main < in.txt > out.txt && diff out.txt expected.txt`
(no output from `diff` means it matches).

## 2. Design walkthrough (follow one BORROW)

1. `Main` builds a `Library` and a `CommandRegistry` (name → `Command`), then runs `CommandLoop`.
2. `CommandLoop` reads `BORROW|S1|B1`, splits on `|`, looks up `"BORROW"` → `BorrowCommand`.
3. `BorrowCommand.execute` calls `library.borrow("S1", "B1")`.
4. `Library.borrow` checks in order: member exists (`MemberRegistry.get`) → item exists (`Catalog.get`)
   → item is `Borrowable` → not already on loan (`LoanRegistry.isOnLoan`) → member under limit (`Member.ensureCanBorrow`).
5. It creates `new Loan(item, member, today)`; the `Loan` sets `dueDay = today + member.getLoanPeriodDays()`.
6. The command prints `OK due on day 14`. If any check fails, an exception is thrown there and `CommandLoop`
   catches it (the only `catch`) and prints `ERROR <message>`.

### Where each rule lives

| Rule | File |
|---|---|
| Limit 3 / 4 / 5 and loan period 14 / 21 / 30 | `domain/member/Student.java`, `Staff.java`, `Faculty.java` |
| Fine ₹2 / ₹1 per day | `domain/item/Book.java`, `Magazine.java` (`FINE_PER_DAY`) |
| Reference books can't be borrowed | `ReferenceBook` does **not** implement `Borrowable` |
| Due day, days late, fine | `domain/loan/Loan.java` |
| One loan per item | `service/LoanRegistry.java` (map keyed by item ID) |
| Report sort orders | comparators in `service/Library.java` |
| Output text | the command classes in `cli/command/` |
| Error messages | each exception class in `domain/exception/` |

### Likely questions

- **Why is `Loan` a class?** It holds data no other class owns (borrow day, due day) and computes days late and the fine. Without it `Library` would juggle parallel maps.
- **Why an interface for `Borrowable` and not a boolean?** `Loan` only accepts a `Borrowable`, so the compiler stops a `ReferenceBook` being lent. It is also Interface Segregation: reference books don't get a fine method they can't use.
- **Why abstract `Member` subclasses instead of an `if` on the type?** Each type supplies its own numbers (polymorphism). A new member type is a new class, not edits across `if` chains (Open/Closed).
- **Why the Command pattern?** Adding a command is one new class plus one `register` line; `CommandLoop` never changes.
- **Why a Facade (`Library`)?** Commands talk to one object; `Catalog`, `MemberRegistry`, `LoanRegistry`, `SimulatedClock` each have one job (Single Responsibility).
- **Why unchecked exceptions with one catch?** Each rule throws where it lives; the loop is the only place that turns a failure into output, so nothing else prints errors.
- **Why `HashMap` + `Comparator`?** O(1) lookup by ID; each report sorts its own way at read time.
- **Patterns used:** Command, Facade, Factory (`MemberFactory`), Template Method (`ensureCanBorrow` uses the subclass's `getMaxItems`), static factory methods on exceptions.

## 3. Live-change drills (practise each once)

| Change asked | What to edit |
|---|---|
| Student limit becomes 4 | `Student.MAX_ITEMS = 4` |
| Faculty loan period becomes 45 days | `Faculty.LOAN_PERIOD_DAYS = 45` |
| Magazine fine becomes ₹3 | `Magazine.FINE_PER_DAY = 3` |
| New member type `GUEST` (1 item, 7 days) | new `Guest extends Member`; add `case "GUEST"` in `MemberFactory` |
| New item type `DVD` (borrowable, ₹5) | new `Dvd extends LibraryItem implements Borrowable`; add `DVD` to `ItemType`; new `AddDvdCommand`; register `ADD_DVD` in `Main` |
| New command `COUNT` → number of items | method in `Library`, new `CountCommand implements Command`, one `register` line in `Main` |
| Fines capped at ₹50 | `Loan.fineAsOf`: `Math.min(50, ...)` |
| Grace period of 2 days | `Loan.daysLate`: `Math.max(0, today - dueDay - 2)` |

After any change: `mvn -q compile`, run a script, then `mvn test` (update the test that checks the old number).

Practise: `git stash` is your undo after each drill.
