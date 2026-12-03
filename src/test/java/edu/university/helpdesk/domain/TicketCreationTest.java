package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TDD Cycle #1 (IT-10) — Ticket Creation & Validation Rules (SR-01, SR-02, SR-08).
 */
class TicketCreationTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-01T09:00:00Z");
    private TicketFactory ticketFactory;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        ticketFactory = new TicketFactory(fixedClock);
    }

    @Test
    void createsValidTicketWithOpenStatusZeroReopensAndSlaDeadline() {
        Ticket ticket = ticketFactory.create(
                "Lab PC fails to boot",
                "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE,
                TicketPriority.MEDIUM,
                "student1"
        );

        assertThat(ticket.getId()).isNotNull();
        assertThat(ticket.getTitle()).isEqualTo("Lab PC fails to boot");
        assertThat(ticket.getDescription()).isEqualTo("PC #12 in Lab C shows blue screen on startup");
        assertThat(ticket.getCategory()).isEqualTo(TicketCategory.HARDWARE);
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.MEDIUM);
        assertThat(ticket.getRequesterId()).isEqualTo("student1");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getReopenCount()).isZero();
        assertThat(ticket.getCreatedAt()).isEqualTo(FIXED_NOW);
        assertThat(ticket.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-02T09:00:00Z"));
    }

    @Test
    void rejectsTitleShorterThan3Characters() {
        assertThatThrownBy(() -> ticketFactory.create(
                "PC",
                "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE,
                TicketPriority.LOW,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("title");
    }

    @Test
    void rejectsTitleLongerThan120Characters() {
        String longTitle = "A".repeat(121);
        assertThatThrownBy(() -> ticketFactory.create(
                longTitle,
                "Valid description with sufficient length",
                TicketCategory.SOFTWARE,
                TicketPriority.LOW,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("title");
    }

    @Test
    void rejectsBlankOrShortDescription() {
        assertThatThrownBy(() -> ticketFactory.create(
                "Wi-Fi down",
                "Too short",
                TicketCategory.NETWORK,
                TicketPriority.HIGH,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("description");
    }

    @Test
    void rejectsNullCategoryOrPriorityOrRequester() {
        assertThatThrownBy(() -> ticketFactory.create(
                "VPN access error",
                "Cannot authenticate to university VPN from off-campus",
                null,
                TicketPriority.HIGH,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("category");

        assertThatThrownBy(() -> ticketFactory.create(
                "VPN access error",
                "Cannot authenticate to university VPN from off-campus",
                TicketCategory.ACCESS,
                null,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("priority");

        assertThatThrownBy(() -> ticketFactory.create(
                "VPN access error",
                "Cannot authenticate to university VPN from off-campus",
                TicketCategory.ACCESS,
                TicketPriority.CRITICAL,
                "   "
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("requester");
    }

    @Test
    void acceptsExactMinimumBoundaryLengths() {
        Ticket ticket = ticketFactory.create(
                "VPN",
                "1234567890",
                TicketCategory.ACCESS,
                TicketPriority.CRITICAL,
                "student1"
        );

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-01T11:00:00Z"));
    }

    @Test
    void rejectsNullTitleAndNullDescriptionAndOverlongDescription() {
        assertThatThrownBy(() -> ticketFactory.create(
                null,
                "Valid description with sufficient length",
                TicketCategory.SOFTWARE,
                TicketPriority.MEDIUM,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("title");

        assertThatThrownBy(() -> ticketFactory.create(
                "Valid title",
                null,
                TicketCategory.SOFTWARE,
                TicketPriority.MEDIUM,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("description");

        assertThatThrownBy(() -> ticketFactory.create(
                "Valid title",
                "D".repeat(1001),
                TicketCategory.SOFTWARE,
                TicketPriority.MEDIUM,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("description");
    }

    @Test
    void trimsWhitespaceBeforeCheckingTitleLengthBounds() {
        assertThatThrownBy(() -> ticketFactory.create(
                "  ab  ",
                "Valid description with sufficient length",
                TicketCategory.HARDWARE,
                TicketPriority.LOW,
                "student1"
        ))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("title");
    }

    @Test
    void computesSlaDeadlinesForAllFourPrioritiesPerSr08() {
        // Closes OI-02: explicitly verify HIGH (+8h) and LOW (+72h) alongside CRITICAL (+2h) and MEDIUM (+24h)
        Ticket critical = ticketFactory.create("Router down", "Core campus router stopped responding", TicketCategory.NETWORK, TicketPriority.CRITICAL, "student1");
        Ticket high = ticketFactory.create("Projector dead", "Classroom B-204 projector HDMI dead", TicketCategory.HARDWARE, TicketPriority.HIGH, "student1");
        Ticket medium = ticketFactory.create("IDE crash", "Lab C IDE crashes when opening project", TicketCategory.SOFTWARE, TicketPriority.MEDIUM, "student1");
        Ticket low = ticketFactory.create("Font request", "Install monospace font on Lab A image", TicketCategory.SOFTWARE, TicketPriority.LOW, "student1");

        assertThat(critical.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-01T11:00:00Z"));
        assertThat(high.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-01T17:00:00Z"));
        assertThat(medium.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-02T09:00:00Z"));
        assertThat(low.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-04T09:00:00Z"));
    }
}
