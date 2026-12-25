package com.actionx.ai.codebase;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CodebaseIntelligenceTest {

    private CodebaseIntelligenceService codebaseService;

    @BeforeEach
    void setUp() {
        codebaseService = new CodebaseIntelligenceService();
    }

    @Test
    void testGetFeatureWorkflowForSecurities() {
        CodebaseIntelligenceService.FeatureWorkflowInfo wf = codebaseService.getFeatureWorkflow("securities");

        Assertions.assertNotNull(wf);
        Assertions.assertEquals("/securities", wf.uiRoute());
        Assertions.assertEquals("SecuritiesComponent (securities.component.ts)", wf.angularComponent());
        Assertions.assertEquals("/api/securities", wf.restEndpoint());
        Assertions.assertEquals("POST", wf.httpMethod());
        Assertions.assertEquals("SECURITY_CREATE", wf.requiredPermission());
        Assertions.assertEquals("securities (columns: id, isin, security_id, ticker, security_name, issuer, security_type, currency, country, market, status)", wf.databaseTable());
    }

    @Test
    void testGetFeatureWorkflowForClients() {
        CodebaseIntelligenceService.FeatureWorkflowInfo wf = codebaseService.getFeatureWorkflow("clients");

        Assertions.assertNotNull(wf);
        Assertions.assertEquals("/clients", wf.uiRoute());
        Assertions.assertEquals("POST", wf.httpMethod());
        Assertions.assertEquals("/api/clients", wf.restEndpoint());
        Assertions.assertEquals("CLIENT_EDIT", wf.requiredPermission());
    }

    @Test
    void testGetApiDefinition() {
        CodebaseIntelligenceService.ApiDefinitionInfo api = codebaseService.getApiDefinition("/api/securities");

        Assertions.assertNotNull(api);
        Assertions.assertEquals("/api/securities", api.endpointPath());
        Assertions.assertEquals("POST", api.httpMethod());
        Assertions.assertEquals("SecurityController.java", api.controllerClass());
    }

    @Test
    void testGetPermissionRequirements() {
        Map<String, Object> perms = codebaseService.getPermissionRequirements("securities");

        Assertions.assertNotNull(perms);
        Assertions.assertEquals("SECURITY_CREATE", perms.get("createPermission"));
    }

    @Test
    void testGetDatabaseSchema() {
        CodebaseIntelligenceService.DatabaseSchemaInfo db = codebaseService.getDatabaseSchema("securities");

        Assertions.assertNotNull(db);
        Assertions.assertEquals("securities", db.tableName());
        Assertions.assertTrue(db.columns().contains("isin"));
    }
}
