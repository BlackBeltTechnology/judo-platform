## ADDED Requirements

### Requirement: Jakarta REST
Applications, exception mappers, message body writers and filters SHALL use `jakarta.ws.rs`. The platform SHALL publish the services of the type `jakarta.ws.rs.core.Application`.

#### Scenario: Generated application
- **WHEN** a bundle registers a service of the type `jakarta.ws.rs.core.Application`
- **THEN** its REST API SHALL be available through CXF
- **AND** the health check SHALL count it as an application
