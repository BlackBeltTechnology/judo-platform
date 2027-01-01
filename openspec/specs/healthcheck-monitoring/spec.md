# Health Check & Monitoring Specification

## Purpose
Provides system health monitoring, diagnostic REST/JMX endpoints, and application lifecycle tracking for the JUDO Platform runtime.

## Architecture
The `HealthCheckActivator` listens for MODEL_CHANGED_EVENT via EventAdmin and dynamically creates health check component configurations. The module provides multiple check types, a servlet endpoint with multiple output formats, and JMX integration.

Key classes:
- `HealthCheckActivator` — event-driven activator that registers/unregisters health checks on model deployment
- `ModelsCheck` — validates model availability and integrity
- `PlatformComponentsCheck` — validates platform service components
- `OperationsCheck` — validates SDK operations availability
- `JaxRsApplicationListener` — monitors JAX-RS application lifecycle
- `ApplicationListener` — application lifecycle monitoring
- `StatusTracker` — tracks overall system status
- `ApplicationInfo` / `ApplicationInfoMBean` — JMX MBean for application information
- `HealthCheckExecutorServlet` — exposes health check REST endpoint
- `ResultJsonSerializer` / `ResultHtmlSerializer` / `ResultTxtSerializer` / `ResultTxtVerboseSerializer` — multiple output format serializers

## Requirements

### Requirement: Event-driven health check registration
HealthCheckActivator SHALL register health checks when models are deployed and unregister them when models are removed.

#### Scenario: Model deployed
- **GIVEN** a model deployment event (MODEL_CHANGED_EVENT)
- **WHEN** HealthCheckActivator handles the event
- **THEN** health check configurations SHALL be created for: ModelsCheck, PlatformComponentsCheck, OperationsCheck, JaxRsApplicationListener, ApplicationListener, StatusTracker

#### Scenario: Activator starts after the event
- **GIVEN** the deployment event of a model was sent before HealthCheckActivator listened
- **WHEN** an `AsmModel`, `PsmModel` or `EsmModel` service of the model is there, or appears later
- **THEN** the same health check configurations SHALL be created, once

#### Scenario: Undeployment event arrives late
- **GIVEN** a model was deployed again and its model service is there
- **WHEN** the UNDEPLOY event of the earlier deployment arrives
- **THEN** the health check configurations SHALL stay until the last model service of that name is gone

#### Scenario: Model undeployed
- **GIVEN** health checks are registered for a model
- **WHEN** the model is undeployed
- **THEN** all associated health check configurations SHALL be removed

### Requirement: Health check REST endpoint
HealthCheckExecutorServlet SHALL expose health check results via HTTP.

#### Scenario: JSON health check
- **WHEN** a GET request is made to the health check endpoint with Accept: application/json
- **THEN** ResultJsonSerializer SHALL return health check results as JSON

#### Scenario: HTML health check
- **WHEN** a GET request is made to the health check endpoint with Accept: text/html
- **THEN** ResultHtmlSerializer SHALL return health check results as HTML

#### Scenario: Text health check
- **WHEN** a GET request is made to the health check endpoint with Accept: text/plain
- **THEN** ResultTxtSerializer SHALL return health check results as plain text

### Requirement: Checks run only on request
The platform SHALL NOT configure the `HealthCheckMonitor` of Felix. It waits for the checks in the threads of `ForkJoinPool.commonPool`, where the HTTP client of the JDK completes the requests the checks wait for.

#### Scenario: Running application
- **GIVEN** a started platform with many models
- **WHEN** `/system/health` is requested regularly
- **THEN** the checks SHALL NOT run into their timeout while Keycloak is available

### Requirement: JMX monitoring
ApplicationInfoMBean SHALL expose application status and information via JMX.

#### Scenario: JMX query
- **WHEN** a JMX client queries ApplicationInfoMBean
- **THEN** the MBean SHALL return current application status, deployed models, and component health

### Requirement: Platform component validation
PlatformComponentsCheck SHALL verify that all required platform services are available.

#### Scenario: All services available
- **GIVEN** all required OSGi services are registered
- **WHEN** PlatformComponentsCheck executes
- **THEN** the check SHALL report healthy status

#### Scenario: Missing service
- **GIVEN** a required OSGi service is not registered
- **WHEN** PlatformComponentsCheck executes
- **THEN** the check SHALL report unhealthy status with the missing service name
