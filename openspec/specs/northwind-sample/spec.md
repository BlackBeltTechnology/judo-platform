# Northwind Sample Application Specification

## Purpose
Provides a reference implementation demonstrating the JUDO Platform's model-driven architecture using the Northwind database schema, with both ESM (Enterprise Service Model) and PSM (Platform Service Model) variants.

## Architecture
The Northwind sample is split across multiple modules:

**ESM variant:**
- `northwind-esm-model` — ESM model definitions transformed via judo-tatami-workflow-maven-plugin into PSM artifacts
- `northwind-esm-rest` — generated JAX-RS REST API from PSM using judo-psm-generator-maven-plugin
- `northwind-esm-sdk` — generated client SDK
- `northwind-esm-internal` — internal implementation classes
- `northwind-esm-app` — application logic with custom interceptors (ChangeShipmentImpl, InternationalOrderInfoInterceptor)
- `northwind-esm-report` — reports using JasperReports 7.0.3 and XDocReport (InternationalOrderInfoJasperReport, InternationalOrderInfoDocxReportWithVelocity)

**PSM variant:**
- `northwind-psm-model` / `northwind-psm-rest` / `northwind-psm-sdk` / `northwind-psm-internal` — equivalent structure using PSM directly

## Requirements

### Requirement: ESM model transformation
The ESM model module SHALL transform ESM definitions into a deployable PSM artifact.

#### Scenario: Model build
- **WHEN** `./mvnw clean install` is run on northwind-esm-model
- **THEN** the judo-tatami-workflow-maven-plugin SHALL transform ESM files into PSM model artifacts, YAML configs, JSON metadata, and script JARs

### Requirement: REST API generation
The REST module SHALL generate JAX-RS endpoints from the PSM model.

#### Scenario: REST code generation
- **GIVEN** a PSM model artifact from the model module
- **WHEN** the judo-psm-generator-maven-plugin processes it
- **THEN** JAX-RS REST API classes SHALL be generated in target/generated-sources

### Requirement: Custom business logic
The app module SHALL support custom operation interceptors for business logic.

#### Scenario: Shipment change
- **GIVEN** an order with shipment details
- **WHEN** a shipment change operation is invoked
- **THEN** ChangeShipmentImpl SHALL execute the custom shipment update logic

#### Scenario: Order info interception
- **GIVEN** an international order query
- **WHEN** InternationalOrderInfoInterceptor intercepts the operation
- **THEN** the interceptor SHALL enrich the response with international order information

### Requirement: Report generation
The report module SHALL generate reports in multiple formats.

#### Scenario: Jasper report
- **GIVEN** order data and the InternationalOrderInfoJasperReport template
- **WHEN** a report is requested
- **THEN** the report SHALL be rendered using JasperReports with data from InternationalOrderInfoDataSourceProvider

#### Scenario: DOCX report with Velocity
- **GIVEN** order data and InternationalOrderInfoDocxReportWithVelocity template
- **WHEN** a report is requested
- **THEN** the report SHALL be rendered as a DOCX document using XDocReport with Velocity templates
