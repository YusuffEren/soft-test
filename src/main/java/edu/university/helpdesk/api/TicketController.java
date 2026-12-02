package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.SlaEvaluationService;
import edu.university.helpdesk.domain.Ticket;
import edu.university.helpdesk.domain.TicketFactory;
import edu.university.helpdesk.domain.TicketLifecycleService;
import edu.university.helpdesk.domain.TicketNotFoundException;
import edu.university.helpdesk.domain.TicketRepository;
import edu.university.helpdesk.domain.TicketStatus;
import edu.university.helpdesk.domain.TicketValidationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketFactory ticketFactory;
    private final TicketLifecycleService lifecycleService;
    private final SlaEvaluationService slaEvaluationService;
    private final TicketRepository ticketRepository;

    public TicketController(
            TicketFactory ticketFactory,
            TicketLifecycleService lifecycleService,
            SlaEvaluationService slaEvaluationService,
            TicketRepository ticketRepository
    ) {
        this.ticketFactory = ticketFactory;
        this.lifecycleService = lifecycleService;
        this.slaEvaluationService = slaEvaluationService;
        this.ticketRepository = ticketRepository;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@RequestBody CreateTicketRequest request) {
        Ticket ticket = ticketFactory.create(
                request.title(),
                request.description(),
                request.category(),
                request.priority(),
                request.requesterId()
        );
        ticketRepository.save(ticket);
        return ResponseEntity
                .created(URI.create("/api/tickets/" + ticket.getId()))
                .body(toResponse(ticket));
    }

    @GetMapping("/{ticketId}")
    public TicketResponse get(@PathVariable UUID ticketId) {
        return toResponse(findTicket(ticketId));
    }

    @PatchMapping("/{ticketId}/status")
    public TicketResponse changeStatus(@PathVariable UUID ticketId, @RequestBody StatusChangeRequest request) {
        requireField(request.targetStatus(), "targetStatus");
        requireField(request.actorRole(), "actorRole");
        if (request.actorId() == null || request.actorId().isBlank()) {
            // OI-05: actorId is required by Form-Based Spec #1; enforced at the REST boundary.
            throw new TicketValidationException("actorId is required");
        }

        Ticket ticket = findTicket(ticketId);
        // One status change per ticket at a time; replaced by optimistic locking in the JPA adapter.
        synchronized (ticket) {
            if (request.targetStatus() == TicketStatus.ASSIGNED) {
                lifecycleService.assign(ticket, request.actorId(), request.actorRole(), request.assigneeId());
            } else {
                lifecycleService.transition(
                        ticket, request.targetStatus(), request.actorId(), request.actorRole(), request.note()
                );
            }
            ticketRepository.save(ticket);
        }
        return toResponse(ticket);
    }

    private Ticket findTicket(UUID ticketId) {
        return ticketRepository.findById(ticketId).orElseThrow(() -> new TicketNotFoundException(ticketId));
    }

    private TicketResponse toResponse(Ticket ticket) {
        return TicketResponse.from(ticket, slaEvaluationService.evaluate(ticket));
    }

    private static void requireField(Object value, String fieldName) {
        if (value == null) {
            throw new TicketValidationException(fieldName + " is required");
        }
    }
}
