## ADDED Requirements

### Requirement: Jakarta applications
The application SHALL run jars that use `jakarta.ws.rs` and `jakarta.servlet`, the same ones that run on Karaf 4.5. The archive SHALL contain CXF 4 and Jetty 12.

#### Scenario: Northwind
- **WHEN** the jars of Northwind that are built for Karaf 4.5 are started
- **THEN** the REST API SHALL answer

#### Scenario: Redirect to a frontend
- **WHEN** a frontend is requested without the slash at the end
- **THEN** the answer SHALL be a redirect with the full address of the server
