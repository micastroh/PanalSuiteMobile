package cl.panalbit.panalsuite.tickets_service.controller;

import cl.panalbit.panalsuite.tickets_service.dto.CommentDto;
import cl.panalbit.panalsuite.tickets_service.dto.CommentRequest;
import cl.panalbit.panalsuite.tickets_service.dto.CreateTicketRequest;
import cl.panalbit.panalsuite.tickets_service.dto.HistoryEntryDto;
import cl.panalbit.panalsuite.tickets_service.dto.TicketDto;
import cl.panalbit.panalsuite.tickets_service.dto.TicketUpdate;
import cl.panalbit.panalsuite.tickets_service.security.AuthInterceptor;
import cl.panalbit.panalsuite.tickets_service.security.CurrentUser;
import cl.panalbit.panalsuite.tickets_service.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @GetMapping
    public List<TicketDto> list(@RequestAttribute(AuthInterceptor.CURRENT_USER) CurrentUser user) {
        return service.list(user).stream().map(TicketDto::from).toList();
    }

    @GetMapping("/{id}")
    public TicketDto get(@PathVariable String id) {
        return TicketDto.from(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto create(@Valid @RequestBody CreateTicketRequest body,
                            @RequestAttribute(AuthInterceptor.CURRENT_USER) CurrentUser user) {
        return TicketDto.from(service.create(body, user));
    }

    @PatchMapping("/{id}")
    public TicketDto update(@PathVariable String id, @RequestBody TicketUpdate body,
                            @RequestAttribute(AuthInterceptor.CURRENT_USER) CurrentUser user) {
        return TicketDto.from(service.update(id, body, user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id,
                       @RequestAttribute(AuthInterceptor.CURRENT_USER) CurrentUser user) {
        service.delete(id, user);
    }

    @GetMapping("/{id}/comments")
    public List<CommentDto> comments(@PathVariable String id) {
        return service.commentsOf(id).stream().map(CommentDto::from).toList();
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto addComment(@PathVariable String id, @Valid @RequestBody CommentRequest body,
                                 @RequestAttribute(AuthInterceptor.CURRENT_USER) CurrentUser user) {
        return CommentDto.from(service.addComment(id, body, user));
    }

    @GetMapping("/{id}/history")
    public List<HistoryEntryDto> history(@PathVariable String id) {
        return service.historyOf(id).stream().map(HistoryEntryDto::from).toList();
    }
}
