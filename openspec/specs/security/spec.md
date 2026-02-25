# Security Specification

## Purpose
Provides authentication, authorization, and identity management for the JUDO Platform, with support for basic realm-based security and Keycloak OAuth2/OIDC integration.

## Architecture
Security is organized in four layers:
1. **Core security** (`security-osgi`) — realm extraction and identity management interfaces
2. **CXF security** (`security-cxf-osgi`) — CXF interceptors for REST API authorization
3. **Keycloak integration** (`security-keycloak-osgi`) — Keycloak connector, realm synchronization, user management, and password policies
4. **Keycloak CXF** (`security-keycloak-cxf-osgi`) — Keycloak-specific CXF login interceptor
5. **Access management** (`accessmanager-osgi`) — access control and authentication interceptor management

Key classes:
- `SecurityActivator` — creates PathInfoRealmExtractorComponent for path-based realm extraction
- `CxfSecurityActivator` / `JudoAuthorizingInterceptorComponent` — CXF authorization interceptor
- `KeycloakSecurityActivator` — creates Keycloak components (connector, realm synchronizer, admin client, user manager, password policies)
- `KeycloakCxfSecurityActivator` / `KeycloakLoginInterceptorComponent` — Keycloak token-based login
- `AccessManagerServiceActivator` / `DefaultAccessManagerComponent` — access control with AuthenticationInterceptorProvider

## Requirements

### Requirement: Realm extraction from request path
The PathInfoRealmExtractorComponent SHALL extract the security realm from the HTTP request path.

#### Scenario: Path-based realm resolution
- **GIVEN** an incoming HTTP request to `/api/northwind/...`
- **WHEN** the security filter processes the request
- **THEN** PathInfoRealmExtractorComponent SHALL extract the realm name from the path

### Requirement: CXF authorization interception
JudoAuthorizingInterceptorComponent SHALL intercept CXF requests and enforce authorization rules.

#### Scenario: Authorized request
- **GIVEN** a request with valid credentials and sufficient permissions
- **WHEN** the CXF interceptor processes the request
- **THEN** the request SHALL be allowed to proceed

#### Scenario: Unauthorized request
- **GIVEN** a request without valid credentials
- **WHEN** the CXF interceptor processes the request
- **THEN** the request SHALL be rejected with an appropriate HTTP error

### Requirement: Keycloak integration
The Keycloak module SHALL connect to a Keycloak server to manage realms, users, and authentication tokens.

#### Scenario: Realm synchronization
- **GIVEN** a KeycloakModel is deployed
- **WHEN** KeycloakRealmSynchronizerComponent activates
- **THEN** the component SHALL synchronize the model's realm configuration with the Keycloak server

#### Scenario: User management
- **GIVEN** a synchronized Keycloak realm
- **WHEN** user CRUD operations are requested
- **THEN** KeycloakUserManagerComponent SHALL create, read, update, or delete users in Keycloak

#### Scenario: Token-based login
- **GIVEN** a CXF request with a Keycloak bearer token
- **WHEN** KeycloakLoginInterceptorComponent intercepts the request
- **THEN** the interceptor SHALL validate the token against Keycloak and establish the user identity

### Requirement: Password policies
The Keycloak module SHALL support configurable password policies.

#### Scenario: Same-email password policy
- **GIVEN** the SameEmailPasswordPolicyComponent is active
- **WHEN** a user attempts to set a password equal to their email
- **THEN** the policy SHALL reject the password

#### Scenario: Same-username password policy
- **GIVEN** the SameUsernamePasswordPolicyComponent is active
- **WHEN** a user attempts to set a password equal to their username
- **THEN** the policy SHALL reject the password

### Requirement: Access control management
DefaultAccessManagerComponent SHALL enforce access control rules defined in the AsmModel.

#### Scenario: Access check
- **GIVEN** an authenticated principal and an operation
- **WHEN** the AccessManager evaluates access
- **THEN** the component SHALL allow or deny based on the model's access rules
