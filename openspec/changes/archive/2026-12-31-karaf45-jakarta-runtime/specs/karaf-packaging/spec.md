## ADDED Requirements

### Requirement: Karaf 4.5 with Jakarta packages
The distributions SHALL run on Karaf 4.5 with its web server. REST, servlet and JAXB services SHALL use the `jakarta` packages. The distributions SHALL NOT contain bundles or features of Karaf 4.4, except the Spring 5.3 features.

#### Scenario: Start of the platform
- **WHEN** the feature `judo-platform-default` is installed on Karaf 4.5
- **THEN** every bundle SHALL be resolved and started
- **AND** the components that need no model SHALL be active

#### Scenario: Spring features
- **WHEN** a feature of the platform needs `spring-jdbc` or `spring-tx`
- **THEN** Spring 5.3 SHALL be installed from the feature file with the classifier `features-spring-legacy`, without the repositories of Karaf 4.4

### Requirement: No javax.xml.bind from the system bundle
The `etc/jre.properties` of the distributions SHALL NOT list `javax.xml.bind` packages, because Karaf 4.5 does not contain them.

#### Scenario: Library with the old JAXB
- **WHEN** a library such as docx4j imports `javax.xml.bind`
- **THEN** it SHALL be connected to an installed bundle with these packages, not to the system bundle
