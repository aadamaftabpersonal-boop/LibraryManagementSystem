package com.lms.service;

import com.lms.domain.exception.ItemNotAvailableException;
import com.lms.domain.exception.ReservationNotAllowedException;
import com.lms.domain.item.Borrowable;
import com.lms.domain.item.ItemStatus;
import com.lms.domain.item.LibraryItem;
import com.lms.domain.loan.Loan;
import com.lms.domain.member.Member;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class Library {

    private static final Comparator<LibraryItem> BY_ID = Comparator.comparing(LibraryItem::getId);

    private static final Comparator<LibraryItem> BY_TITLE_THEN_ID =
            Comparator.comparing(LibraryItem::getTitle).thenComparing(LibraryItem::getId);

    private static final Comparator<Loan> BY_DUE_DAY_THEN_ITEM_ID =
            Comparator.comparingInt(Loan::getDueDay).thenComparing(loan -> loan.getItem().getId());

    private final Catalog catalog = new Catalog();
    private final MemberRegistry members = new MemberRegistry();
    private final LoanRegistry loans = new LoanRegistry();
    private final SimulatedClock clock = new SimulatedClock();
    private final ReservationQueue reservations = new ReservationQueue();

    public void addItem(LibraryItem item) {
        catalog.add(item);
    }

    public void addMember(Member member) {
        members.add(member);
    }

    public Loan borrow(String memberId, String itemId) {
        Member member = members.get(memberId);
        LibraryItem item = catalog.get(itemId);
        Borrowable borrowable = requireBorrowable(item);
        if (loans.isOnLoan(itemId)) {
            throw ItemNotAvailableException.onLoan(itemId);
        }
        member.ensureCanBorrow(loans.countFor(memberId));

        Loan loan = new Loan(borrowable, member, clock.today());
        loans.open(loan);
        return loan;
    }

    /**
     * Takes the item back and works out the fine. If members are waiting for it,
     * the item goes straight to the first one who is below their limit.
     */
    public ReturnResult returnItem(String itemId) {
        catalog.get(itemId);
        Loan returned = loans.close(itemId);
        int fine = returned.fineAsOf(clock.today());
        return new ReturnResult(fine, issueToNextWaiting(returned.getItem()));
    }

    public void reserve(String memberId, String itemId) {
        Member member = members.get(memberId);
        LibraryItem item = catalog.get(itemId);
        requireBorrowable(item);
        Loan current = loans.find(itemId)
                .orElseThrow(() -> ReservationNotAllowedException.available(itemId));
        if (current.getMember().equals(member)) {
            throw ReservationNotAllowedException.alreadyHolds(memberId, itemId);
        }
        if (reservations.contains(itemId, memberId)) {
            throw ReservationNotAllowedException.alreadyReserved(memberId, itemId);
        }
        reservations.add(itemId, member);
    }

    private Optional<Loan> issueToNextWaiting(Borrowable item) {
        for (Member waiting : reservations.waitingFor(item.getId())) {
            if (waiting.canBorrow(loans.countFor(waiting.getId()))) {
                reservations.remove(item.getId(), waiting);
                Loan loan = new Loan(item, waiting, clock.today());
                loans.open(loan);
                return Optional.of(loan);
            }
        }
        return Optional.empty();
    }

    private static Borrowable requireBorrowable(LibraryItem item) {
        if (item instanceof Borrowable borrowable) {
            return borrowable;
        }
        throw ItemNotAvailableException.notBorrowable(item.getId());
    }

    public List<LibraryItem> search(String text) {
        String needle = text.toLowerCase(Locale.ROOT);
        return catalog.all().stream()
                .filter(item -> item.getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(BY_TITLE_THEN_ID)
                .toList();
    }

    public List<Loan> loansOf(String memberId) {
        members.get(memberId);
        return loans.loansOf(memberId).stream()
                .sorted(BY_DUE_DAY_THEN_ITEM_ID)
                .toList();
    }

    public List<Loan> overdueLoans() {
        int today = clock.today();
        Comparator<Loan> mostLateFirst = Comparator
                .comparingInt((Loan loan) -> loan.daysLate(today)).reversed()
                .thenComparing(loan -> loan.getItem().getId());
        return loans.all().stream()
                .filter(loan -> loan.isOverdue(today))
                .sorted(mostLateFirst)
                .toList();
    }

    public List<LibraryItem> inventory() {
        return catalog.all().stream()
                .sorted(BY_ID)
                .toList();
    }

    public ItemStatus statusOf(LibraryItem item) {
        if (!(item instanceof Borrowable)) {
            return ItemStatus.NOT_BORROWABLE;
        }
        return loans.isOnLoan(item.getId()) ? ItemStatus.ON_LOAN : ItemStatus.AVAILABLE;
    }

    public Optional<Loan> findLoan(String itemId) {
        return loans.find(itemId);
    }

    public int today() {
        return clock.today();
    }

    public int advance(int days) {
        return clock.advance(days);
    }
}
