package com.lms.service;

import com.lms.domain.exception.ItemNotAvailableException;
import com.lms.domain.exception.ItemNotFoundException;
import com.lms.domain.exception.MemberNotFoundException;
import com.lms.domain.exception.ReservationNotAllowedException;
import com.lms.domain.item.Book;
import com.lms.domain.item.ReferenceBook;
import com.lms.domain.loan.Loan;
import com.lms.domain.member.Staff;
import com.lms.domain.member.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationTest {

    private Library library;

    @BeforeEach
    void setUp() {
        library = new Library();
        library.addItem(new Book("B1", "Introduction to Algorithms", "Cormen"));
        library.addItem(new Book("B2", "Modern Operating Systems", "Tanenbaum"));
        library.addItem(new Book("B3", "The Art of Computer Programming", "Knuth"));
        library.addItem(new Book("B4", "Compilers", "Aho"));
        library.addItem(new ReferenceBook("R1", "Mahabharata", "Vyasa"));
        library.addMember(new Student("S1", "Ananya Rao"));
        library.addMember(new Student("S2", "Kiran Das"));
        library.addMember(new Staff("T1", "Ravi Kumar"));
    }

    @Test
    void cannotReserveAnAvailableItem() {
        assertThatThrownBy(() -> library.reserve("S2", "B1"))
                .isInstanceOf(ReservationNotAllowedException.class)
                .hasMessage("B1 is available");
    }

    @Test
    void cannotReserveAnItemYouHold() {
        library.borrow("S1", "B1");

        assertThatThrownBy(() -> library.reserve("S1", "B1"))
                .isInstanceOf(ReservationNotAllowedException.class)
                .hasMessage("S1 already has B1");
    }

    @Test
    void cannotReserveTheSameItemTwice() {
        library.borrow("S1", "B1");
        library.reserve("S2", "B1");

        assertThatThrownBy(() -> library.reserve("S2", "B1"))
                .isInstanceOf(ReservationNotAllowedException.class)
                .hasMessage("S2 already reserved B1");
    }

    @Test
    void unknownIdsAndReferenceBooksGiveTheUsualErrors() {
        assertThatThrownBy(() -> library.reserve("X1", "B1")).isInstanceOf(MemberNotFoundException.class);
        assertThatThrownBy(() -> library.reserve("S1", "B9")).isInstanceOf(ItemNotFoundException.class);
        assertThatThrownBy(() -> library.reserve("S1", "R1"))
                .isInstanceOf(ItemNotAvailableException.class)
                .hasMessage("R1 cannot be borrowed");
    }

    @Test
    void returnWithNoReservationIssuesNothing() {
        library.borrow("S1", "B1");

        ReturnResult result = library.returnItem("B1");

        assertThat(result.fine()).isZero();
        assertThat(result.issued()).isEmpty();
    }

    @Test
    void returnIssuesToTheFirstWaitingMember() {
        library.borrow("S1", "B1");
        library.reserve("S2", "B1");
        library.reserve("T1", "B1");
        library.advance(5);

        Loan issued = library.returnItem("B1").issued().orElseThrow();

        assertThat(issued.getMember().getId()).isEqualTo("S2");
        assertThat(issued.getDueDay()).isEqualTo(19);
        assertThat(library.findLoan("B1")).contains(issued);
    }

    @Test
    void memberAtTheirLimitIsSkippedAndStaysInTheQueue() {
        library.borrow("S1", "B1");
        library.reserve("S2", "B1");
        library.reserve("T1", "B1");
        library.borrow("S2", "B2");
        library.borrow("S2", "B3");
        library.borrow("S2", "B4");

        Loan toStaff = library.returnItem("B1").issued().orElseThrow();
        assertThat(toStaff.getMember().getId()).isEqualTo("T1");

        library.returnItem("B2");
        Loan toStudent = library.returnItem("B1").issued().orElseThrow();
        assertThat(toStudent.getMember().getId()).isEqualTo("S2");
    }
}
