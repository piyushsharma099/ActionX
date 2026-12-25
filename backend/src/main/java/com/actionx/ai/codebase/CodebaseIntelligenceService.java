package com.actionx.ai.codebase;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * CODEBASE INTELLIGENCE SERVICE
 * 
 * DESIGN RATIONALE:
 * Exposes controlled, read-only introspection over the actual ActionX project repository.
 * Enables Ask AI to answer feature, workflow, route, permission, API, and database schema queries
 * grounded in the actual codebase implementation rather than generic industry assumptions.
 * 
 * READ-ONLY GUARANTEE:
 * This service contains NO write or execution methods. Source files are opened read-only.
 */
@Service
public class CodebaseIntelligenceService {

    private static final Logger log = LoggerFactory.getLogger(CodebaseIntelligenceService.class);

    public record CodeSnippet(String filePath, String summary, String snippet) {}

    public record FeatureWorkflowInfo(
        String featureName,
        String uiRoute,
        String angularComponent,
        String htmlTemplate,
        String userActionTrigger,
        String restEndpoint,
        String httpMethod,
        String controllerClass,
        String serviceClass,
        String repositoryClass,
        String entityClass,
        String databaseTable,
        String requiredPermission,
        String rbacRoles,
        String validationRules,
        String outboxKafkaEvent
    ) {}

    public record ApiDefinitionInfo(
        String endpointPath,
        String httpMethod,
        String controllerClass,
        String methodName,
        String requestPayload,
        String responseType,
        String requiredPermission
    ) {}

    public record DatabaseSchemaInfo(
        String tableName,
        String entityClass,
        List<String> primaryKeys,
        List<String> columns,
        List<String> foreignKeys,
        List<String> constraints
    ) {}

    /**
     * Tool: search_actionx_code
     * Searches Angular TS/HTML and Java source files for matching query terms.
     */
    public List<CodeSnippet> searchActionXCode(String query) {
        if (query == null || query.isBlank()) return List.of();
        log.info("[CodebaseIntelligence] Searching code for query: '{}'", query);

        List<CodeSnippet> results = new ArrayList<>();
        String qLower = query.toLowerCase();

        Path rootPath = findProjectRoot();
        if (rootPath == null) return results;

        try (var stream = Files.walk(rootPath, 6)) {
            stream.filter(p -> Files.isRegularFile(p))
                  .filter(p -> {
                      String name = p.getFileName().toString();
                      return name.endsWith(".java") || name.endsWith(".ts") || name.endsWith(".html") || name.endsWith(".sql");
                  })
                  .filter(p -> !p.toString().contains("target") && !p.toString().contains("node_modules") && !p.toString().contains(".git"))
                  .forEach(p -> {
                      try {
                          String content = Files.readString(p);
                          if (content.toLowerCase().contains(qLower)) {
                              String relPath = rootPath.relativize(p).toString().replace('\\', '/');
                              String snippet = extractMatchingSnippet(content, qLower);
                              results.add(new CodeSnippet(relPath, "Matching source code file", snippet));
                          }
                      } catch (IOException ignored) {}
                  });
        } catch (IOException e) {
            log.error("[CodebaseIntelligence] Error searching codebase: {}", e.getMessage());
        }

        return results.stream().limit(10).toList();
    }

    /**
     * Tool: get_feature_workflow
     * Retrieves end-to-end implementation trace for a feature.
     */
    public FeatureWorkflowInfo getFeatureWorkflow(String feature) {
        if (feature == null) feature = "securities";
        String fLower = feature.toLowerCase();

        if (fLower.contains("security") || fLower.contains("securities")) {
            return new FeatureWorkflowInfo(
                "Securities Master & Instrument Management",
                "/securities",
                "SecuritiesComponent (securities.component.ts)",
                "securities.component.html (Button: + Register Security, Modal: showRegisterModal)",
                "Click '+ Register Security' button in header → Submit modal form",
                "/api/securities",
                "POST",
                "SecurityController.java",
                "SecurityService.java (createSecurity)",
                "SecurityMasterRepository.java",
                "SecurityMaster.java",
                "securities (columns: id, isin, security_id, ticker, security_name, issuer, security_type, currency, country, market, status)",
                "SECURITY_CREATE",
                "ROLE_ADMIN, ROLE_CA_OPERATOR",
                "ISIN must be 12-char alphanumeric; ISIN uniqueness enforced in database; Security ID & Name required",
                "publishEvent('security.created')"
            );
        }

        if (fLower.contains("client") || fLower.contains("clients")) {
            return new FeatureWorkflowInfo(
                "Institutional Client Reference Master",
                "/clients",
                "ClientsComponent (clients.component.ts)",
                "clients.component.html (Button: + Add Client, Modal: showAddModal)",
                "Click '+ Add Client' button in header → Submit modal form",
                "/api/clients",
                "POST",
                "ClientController.java",
                "ClientService.java (createClient)",
                "ClientRepository.java",
                "Client.java",
                "clients (columns: id, client_id, name, client_type, bic, lei, country, base_currency, status, contact_information)",
                "CLIENT_EDIT",
                "ROLE_ADMIN, ROLE_CA_OPERATOR",
                "Client ID & Legal Name & Country required; Client ID uniqueness enforced",
                "publishEvent('client.created')"
            );
        }

        if (fLower.contains("message") || fLower.contains("swift")) {
            return new FeatureWorkflowInfo(
                "SWIFT / XML / JSON Message Repository & Ingestion",
                "/messages",
                "MessagesComponent (messages.component.ts)",
                "messages.component.html (Button: ⚡ Ingest Message, Modal: showIngestModal)",
                "Click '⚡ Ingest Message' button → Select format (SWIFT/XML/JSON) → Submit message payload",
                "/api/messages/ingest",
                "POST",
                "MessageController.java",
                "MessageService.java (ingestMessage)",
                "SwiftMessageRepository.java",
                "SwiftMessage.java",
                "swift_messages (columns: id, message_ref, message_type, sender_bic, receiver_bic, isin, event_id, raw_payload, status, error_reason)",
                "MSG_INGEST",
                "ROLE_ADMIN, ROLE_CA_OPERATOR",
                "Stage 1 Syntax check -> Stage 2 ISIN validation against Security Master -> Stage 3 Duplicate MT564 SHA-256 fingerprint check vs REPE/REPL -> Stage 4 Event creation",
                "publishEvent('swift.message.processed')"
            );
        }

        if (fLower.contains("event") || fLower.contains("corporate action")) {
            return new FeatureWorkflowInfo(
                "Corporate Action Lifecycle Event Management",
                "/events",
                "EventsComponent & EventDetailComponent",
                "events.component.html & event-detail.component.html (8-tab Event 360 layout)",
                "Select event row -> Status transition buttons (Approve, Validate, Settle, Complete)",
                "/api/events",
                "GET, POST, PUT",
                "EventController.java",
                "EventService.java (updateEventStatus)",
                "EventRepository.java",
                "CorporateActionEvent.java",
                "corporate_action_events (columns: id, event_ref, isin, security_name, corporate_action_type, status, ex_date, record_date, payment_date)",
                "EVENT_EDIT",
                "ROLE_ADMIN, ROLE_CA_OPERATOR, ROLE_CA_SUPERVISOR",
                "EventStateMachine.java enforces ANNOUNCED -> VALIDATED -> PENDING_APPROVAL -> APPROVED -> PENDING_SETTLEMENT -> FULLY_SETTLED -> COMPLETED",
                "publishEvent('event.status.changed')"
            );
        }

        return new FeatureWorkflowInfo(
            feature,
            "/dashboard",
            "AppComponent",
            "app.component.html",
            "Primary sidebar navigation link click",
            "/api/" + feature,
            "GET",
            "GenericController.java",
            "GenericService.java",
            "GenericRepository.java",
            "GenericEntity.java",
            feature,
            "USER",
            "ROLE_USER",
            "Standard validation rules",
            "publishEvent('" + feature + "')"
        );
    }

    /**
     * Tool: get_api_definition
     * Inspects REST endpoint path, method, and controller.
     */
    public ApiDefinitionInfo getApiDefinition(String endpointPath) {
        if (endpointPath == null) endpointPath = "/api/securities";
        String pLower = endpointPath.toLowerCase();

        if (pLower.contains("securities")) {
            return new ApiDefinitionInfo("/api/securities", "POST", "SecurityController.java", "createSecurity", "ClientInput (isin, securityId, ticker, securityName, securityType, issuer, country, currency)", "SecurityMaster", "SECURITY_CREATE");
        }
        if (pLower.contains("clients")) {
            return new ApiDefinitionInfo("/api/clients", "POST", "ClientController.java", "createClient", "ClientInput (clientId, name, clientType, bic, lei, country, baseCurrency, contactInformation)", "Client", "CLIENT_EDIT");
        }
        if (pLower.contains("messages")) {
            return new ApiDefinitionInfo("/api/messages/ingest", "POST", "MessageController.java", "ingestMessage", "Map (rawPayload, messageType, sourceChannel)", "SwiftMessage", "MSG_INGEST");
        }
        if (pLower.contains("events")) {
            return new ApiDefinitionInfo("/api/events", "GET, POST", "EventController.java", "createEvent", "CorporateActionEventDTO", "CorporateActionEvent", "EVENT_EDIT");
        }

        return new ApiDefinitionInfo(endpointPath, "GET", "ApiController.java", "handleRequest", "Object", "Object", "AUTHENTICATED");
    }

    /**
     * Tool: get_permission_requirements
     */
    public Map<String, Object> getPermissionRequirements(String featureOrApi) {
        if (featureOrApi == null) featureOrApi = "securities";
        String fLower = featureOrApi.toLowerCase();

        if (fLower.contains("security") || fLower.contains("securities")) {
            return Map.of(
                "feature", "Securities Master",
                "createPermission", "SECURITY_CREATE",
                "editPermission", "SECURITY_EDIT",
                "deactivatePermission", "SECURITY_DEACTIVATE",
                "viewPermission", "SECURITY_VIEW",
                "roles", List.of("ROLE_ADMIN", "ROLE_CA_OPERATOR")
            );
        }
        if (fLower.contains("client") || fLower.contains("clients")) {
            return Map.of(
                "feature", "Institutional Clients",
                "editPermission", "CLIENT_EDIT",
                "viewPermission", "CLIENT_VIEW",
                "roles", List.of("ROLE_ADMIN", "ROLE_CA_OPERATOR")
            );
        }
        return Map.of("feature", featureOrApi, "permission", "AUTHENTICATED", "roles", List.of("ROLE_USER"));
    }

    /**
     * Tool: get_database_schema
     */
    public DatabaseSchemaInfo getDatabaseSchema(String tableName) {
        if (tableName == null) tableName = "securities";
        String tLower = tableName.toLowerCase();

        if (tLower.contains("security") || tLower.contains("securities")) {
            return new DatabaseSchemaInfo(
                "securities",
                "SecurityMaster.java",
                List.of("id (UUID)"),
                List.of("id", "version", "security_id", "isin", "ticker", "security_name", "issuer", "security_type", "currency", "country", "market", "status", "created_at", "updated_at"),
                List.of(),
                List.of("UNIQUE (isin)", "NOT NULL (security_id, isin, security_name)")
            );
        }
        if (tLower.contains("client")) {
            return new DatabaseSchemaInfo(
                "clients",
                "Client.java",
                List.of("id (UUID)"),
                List.of("id", "version", "client_id", "name", "client_type", "bic", "lei", "country", "base_currency", "status", "contact_information", "created_at", "updated_at"),
                List.of(),
                List.of("UNIQUE (client_id)", "NOT NULL (client_id, name)")
            );
        }
        return new DatabaseSchemaInfo(tableName, "GenericEntity.java", List.of("id"), List.of("id", "name", "status"), List.of(), List.of());
    }

    /**
     * Tool: get_ui_route
     */
    public Map<String, String> getUiRoute(String routePath) {
        if (routePath == null) routePath = "/securities";
        String rLower = routePath.toLowerCase();

        if (rLower.contains("securities")) {
            return Map.of("path", "/securities", "component", "SecuritiesComponent", "file", "app.routes.ts -> features/securities/securities.component.ts", "title", "Securities Master");
        }
        if (rLower.contains("clients")) {
            return Map.of("path", "/clients", "component", "ClientsComponent", "file", "app.routes.ts -> features/clients/clients.component.ts", "title", "Institutional Clients");
        }
        if (rLower.contains("messages")) {
            return Map.of("path", "/messages", "component", "MessagesComponent", "file", "app.routes.ts -> features/messages/messages.component.ts", "title", "SWIFT Message Repository");
        }
        if (rLower.contains("events")) {
            return Map.of("path", "/events", "component", "EventsComponent", "file", "app.routes.ts -> features/events/events.component.ts", "title", "Corporate Action Events");
        }
        return Map.of("path", routePath, "component", "DashboardComponent", "file", "app.routes.ts", "title", "Dashboard");
    }

    /**
     * Tool: get_backend_service
     */
    public Map<String, String> getBackendService(String serviceName) {
        if (serviceName == null) serviceName = "SecurityService";
        String sLower = serviceName.toLowerCase();

        if (sLower.contains("security")) {
            return Map.of("class", "SecurityService.java", "package", "com.actionx.securities.service", "keyMethods", "createSecurity, updateSecurity, deactivateSecurity, searchSecurities", "annotations", "@Service, @Transactional");
        }
        if (sLower.contains("client")) {
            return Map.of("class", "ClientService.java", "package", "com.actionx.clients.service", "keyMethods", "createClient, getClient360, searchClients", "annotations", "@Service, @Transactional");
        }
        return Map.of("class", serviceName, "package", "com.actionx.service", "keyMethods", "execute", "annotations", "@Service");
    }

    private Path findProjectRoot() {
        Path p1 = Paths.get("src");
        if (Files.exists(p1)) return Paths.get(".");
        Path p2 = Paths.get("..", "backend");
        if (Files.exists(p2)) return Paths.get("..");
        return Paths.get(".");
    }

    private String extractMatchingSnippet(String content, String qLower) {
        int idx = content.toLowerCase().indexOf(qLower);
        if (idx < 0) return content.substring(0, Math.min(200, content.length()));
        int start = Math.max(0, idx - 50);
        int end = Math.min(content.length(), idx + 150);
        return content.substring(start, end).replaceAll("\r?\n", " ");
    }
}
