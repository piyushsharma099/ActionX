package com.actionx.clients.web;

import com.actionx.clients.domain.Account;
import com.actionx.clients.domain.Client;
import com.actionx.clients.dto.Client360Dto;
import com.actionx.clients.dto.ClientInput;
import com.actionx.clients.dto.ClientSearchCriteria;
import com.actionx.clients.repository.AccountRepository;
import com.actionx.clients.service.ClientService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private static final Logger log = LoggerFactory.getLogger(ClientController.class);

    private final ClientService clientService;
    private final AccountRepository accountRepository;

    public ClientController(ClientService clientService, AccountRepository accountRepository) {
        this.clientService = clientService;
        this.accountRepository = accountRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLIENT_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Page<Client> search(
            @RequestParam(required = false) String clientId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String clientType,
            @RequestParam(required = false) String bic,
            @RequestParam(required = false) String lei,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            Pageable pageable) {
        log.info("[ClientController] Searching clients with ClientID={}, BIC={}, Status={}", clientId, bic, status);
        ClientSearchCriteria criteria = new ClientSearchCriteria(clientId, name, clientType, bic, lei, country, status, query);
        return clientService.search(criteria, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENT_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Client getById(@PathVariable UUID id) {
        return clientService.findById(id).orElseThrow();
    }

    @GetMapping("/{id}/360")
    @PreAuthorize("hasAuthority('CLIENT_VIEW') or hasAuthority('EVENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public Client360Dto getClient360(@PathVariable String id) {
        return clientService.getClient360(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CLIENT_EDIT') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public Client create(@Valid @RequestBody ClientInput input, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        log.info("[ClientController] User {} creating client ID={}", username, input.clientId());
        return clientService.create(input, username);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENT_EDIT') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public Client update(@PathVariable UUID id, @Valid @RequestBody ClientInput input, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        log.info("[ClientController] User {} updating client ID={}", username, id);
        return clientService.update(id, input, username);
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('CLIENT_EDIT') or hasRole('ADMIN') or hasRole('CA_OPERATOR')")
    public Client deactivate(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> body, Principal principal) {
        String username = principal != null ? principal.getName() : "admin";
        String reason = body != null ? body.get("reason") : "Deactivated by operator";
        log.info("[ClientController] User {} deactivating client ID={} (Reason: {})", username, id, reason);
        return clientService.deactivate(id, reason, username);
    }

    @GetMapping("/{id}/accounts")
    @PreAuthorize("hasAuthority('ACCOUNT_VIEW') or hasAuthority('CLIENT_VIEW') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR') or hasRole('VIEWER')")
    public List<Account> getAccounts(@PathVariable UUID id) {
        return clientService.getAccountsByClient(id);
    }
}
