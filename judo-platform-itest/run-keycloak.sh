#!/bin/bash

docker run -d --rm \
    --name keycloak-itest \
    -p 10000:8080 \
    -e KEYCLOAK_USER=admin \
    -e KEYCLOAK_PASSWORD=judo \
    -d jboss/keycloak:12.0.4
