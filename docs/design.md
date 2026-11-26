# Design

## Nouns → Classes
- Items: LibraryItem (abstract), Book, Magazine, ReferenceBook
- Members: Member (abstract), Student, Staff, Faculty
- Loan, Library (coordinator), Catalog, MemberRegistry, LoanRegistry, SimulatedClock
- Reservations (bonus): ReservationQueue, ReturnResult
- Capability: Borrowable (interface)

## Verbs → Methods
- add item / member → Library.addItem / addMember
- borrow → Library.borrow(memberId, itemId)
- return → Library.returnItem(itemId)
- advance → Library.advance(days) → SimulatedClock.advance(days)
- search / list loans / overdue / inventory → Library.search / loansOf / overdueLoans / inventory
- reserve → Library.reserve(memberId, itemId)

## Where Each Rule Lives

| Rule                                   | Home                                            |
|----------------------------------------|-------------------------------------------------|
| Max items at once (3 / 4 / 5)          | Student / Staff / Faculty `getMaxItems()`       |
| Loan period (14 / 21 / 30 days)        | Student / Staff / Faculty `getLoanPeriodDays()` |
| Can it be borrowed?                    | Implements `Borrowable` or not                  |
| Fine per day (₹2 book / ₹1 magazine)   | Book / Magazine `getFinePerDay()`               |
| Due day = borrow day + loan period     | `Loan` constructor                              |
| Fine = days late × rate, 0 if on time  | `Loan.fineAsOf(today)`                          |
| Item on loan to only one member        | `LoanRegistry` (map keyed by item ID)           |
| Member limit check                     | `Member.ensureCanBorrow(currentLoans)`          |
| Time only moves via ADVANCE            | `SimulatedClock`                                |
| Report sort orders                     | `Comparator` constants / local comparator in `Library` |
| Reservation queue order (first come)   | `ReservationQueue` (list per item ID)           |
| Who gets a returned reserved item      | `Library.issueToNextWaiting` using `Member.canBorrow` |

## Failures → Exceptions

| Failure                   | Exception                    | Thrown by                   |
|---------------------------|------------------------------|-----------------------------|
| Unknown item ID           | ItemNotFoundException        | `Catalog.get(id)`           |
| Unknown member ID         | MemberNotFoundException      | `MemberRegistry.get(id)`    |
| Item already on loan      | ItemNotAvailableException    | `Library.borrow`            |
| Item not borrowable       | ItemNotAvailableException    | `Library.borrow`            |
| Member at limit           | BorrowLimitExceededException | `Member.ensureCanBorrow`    |
| Return of item not on loan| ItemNotOnLoanException       | `LoanRegistry.close(itemId)`|
| Reserve available item    | ReservationNotAllowedException | `Library.reserve`         |
| Reserve item you hold     | ReservationNotAllowedException | `Library.reserve`         |
| Reserve the same item twice | ReservationNotAllowedException | `Library.reserve`       |

All extend `LibraryException` (unchecked) and are caught once, in `CommandLoop`,
which prints `ERROR <message>` and continues.

## Decisions
- **Loan is a class**: it owns the borrow day and due day, and computes days late and fines.
- **Borrowable is an interface**: borrowing is a capability only some items have.
- **Command pattern**: each command is a class in a map; adding one doesn't change the loop.
- **Library is a Facade** over Catalog, MemberRegistry, LoanRegistry and SimulatedClock.
- **Storage uses HashMap**; each report sorts with its own `Comparator`.
- **BORROW check order**: member → item → borrowable → on loan → limit.
- **Exceptions build their own messages** from the data they receive, so each message is written once.
- **SEARCH sorts by title exactly as written** (case-sensitive `String` order), then by ID; the match itself is case-insensitive.
- **OVERDUE sorts with a comparator built per call**, because days late depend on today.
- **RETURN returns a `ReturnResult`** (fine + optional new loan) so the command can print the hand-over without the service printing anything.
- **RESERVE check order**: member → item → borrowable → on loan → already holds → already reserved.
