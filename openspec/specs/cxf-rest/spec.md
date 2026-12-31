# CXF REST Services Specification

## Purpose
Manages the lifecycle of Apache CXF JAX-RS applications for the JUDO Platform, including REST endpoint exposure, exception mapping, payload serialization, and request/response interceptors.

## Architecture
The `CxfActivator` tracks AsmModel services via `AsmModelTracker` and dynamically creates CXF contexts with interceptors for each deployed model. The module registers exception mappers, payload writers, content type filters, and fault interceptors as OSGi services.

Key classes:
- `CxfActivator` — creates/removes CXF context configurations and interceptor registrations per model
- `AsmModelTracker` — ServiceTracker that monitors AsmModel services and triggers CXF setup
- `ClientExceptionMapperComponent` — maps client exceptions to JAX-RS responses
- `RuntimeExceptionMapperComponent` — maps runtime exceptions to JAX-RS responses
- `PayloadMessageBodyWriterComponent` — serializes JUDO payloads to HTTP response bodies
- `SetDefaultContentTypePreMatchContainerRequestFilterComponent` — sets default Content-Type on requests
- `FaultInterceptorComponent` — intercepts CXF faults for custom error handling
- `JudoDefaultObjectMapperActivator` (jackson-objectmapper module) — registers Jackson ObjectMapper service

## Requirements

### Requirement: Dynamic REST endpoint lifecycle
CxfActivator SHALL create and destroy CXF JAX-RS application contexts based on model deployment.

#### Scenario: Model deployed
- **GIVEN** an AsmModel is registered in the OSGi registry
- **WHEN** AsmModelTracker detects the new model
- **THEN** CxfActivator SHALL create CXF context configuration with interceptors, exception mappers, and payload writers

#### Scenario: Model undeployed
- **GIVEN** a CXF context exists for a deployed model
- **WHEN** the AsmModel is unregistered
- **THEN** CxfActivator SHALL remove the CXF context and all associated interceptor configurations

### Requirement: Exception mapping
The module SHALL map Java exceptions to appropriate HTTP responses.

#### Scenario: Client exception
- **GIVEN** a JAX-RS request that triggers a client-side error
- **WHEN** ClientExceptionMapperComponent processes the exception
- **THEN** the mapper SHALL return an appropriate 4xx HTTP response

#### Scenario: Runtime exception
- **GIVEN** a JAX-RS request that triggers an unexpected runtime error
- **WHEN** RuntimeExceptionMapperComponent processes the exception
- **THEN** the mapper SHALL return a 500 HTTP response with error details

### Requirement: Payload serialization
PayloadMessageBodyWriterComponent SHALL serialize JUDO entity payloads to JSON HTTP response bodies.

#### Scenario: Entity response
- **GIVEN** a dispatcher returns a JUDO entity payload
- **WHEN** the response is serialized
- **THEN** PayloadMessageBodyWriterComponent SHALL write the payload as JSON using the registered ObjectMapper

### Requirement: Default content type
SetDefaultContentTypePreMatchContainerRequestFilterComponent SHALL set a default Content-Type header on requests that lack one.

#### Scenario: Missing Content-Type
- **GIVEN** an incoming HTTP request without a Content-Type header
- **WHEN** the pre-match filter processes the request
- **THEN** the filter SHALL set Content-Type to application/json

### Requirement: Jackson ObjectMapper registration
JudoDefaultObjectMapperActivator SHALL register a configured Jackson ObjectMapper as an OSGi service.

#### Scenario: ObjectMapper activation
- **WHEN** the JudoDefaultObjectMapperActivator component activates
- **THEN** an ObjectMapper service SHALL be registered with properties source=judo-services-jackson-objectmapper and type=extended

### Requirement: Jakarta REST
Applications, exception mappers, message body writers and filters SHALL use `jakarta.ws.rs`. The platform SHALL publish the services of the type `jakarta.ws.rs.core.Application`.

#### Scenario: Generated application
- **WHEN** a bundle registers a service of the type `jakarta.ws.rs.core.Application`
- **THEN** its REST API SHALL be available through CXF
- **AND** the health check SHALL count it as an application
