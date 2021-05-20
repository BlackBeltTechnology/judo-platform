#!/bin/bash


INSTANCE_NAME=postgres-judo

# Test running instance is presented or doesn't
INSTANCE_RUNNING=$(docker ps | grep $INSTANCE_NAME | sed -e 's/^[[:space:]]*//')
INSTANCE_EXIST=$(docker ps -a | grep $INSTANCE_NAME | sed -e 's/^[[:space:]]*//')

if [ ! -z "$INSTANCE_RUNNING" ]; then
  echo -e "${YELLOW}Instance is running, stopping...${NC}"
  docker stop $INSTANCE_NAME
fi


if [ ! -z "$INSTANCE_EXIST" ]; then
  echo -e "${YELLOW}Instance exists, remove...${NC}"
  docker rm $INSTANCE_NAME
fi

## Creating new instance
docker run -d \
     --name $INSTANCE_NAME \
     -e PGDATA=/var/lib/postgresql/pgdata \
     -e POSTGRES_USER=judo \
     -e POSTGRES_PASSWORD=judo \
     -p 5432:5432 \
     postgres

export JUDO_PLATFORM_RDBMS_DIALECT=postgresql

export JUDO_STARTUP_FEATURE=judo-platform-example-northwind-esm
export JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle
export JUDO_PLATFORM_KEYCLOAK_MANAGEMENT_ENABLED=false
export JUDO_PLATFORM_USER_MANAGER_ENABLED=false
export JUDO_PLATFORM_OPTIMISTIC_LOCK_ENABLED=false
export JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=https://sso.judo.technology/auth
export JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY=SAME_EMAIL
export JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET=c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c
export JUDO_PLATFORM_CXF_LOGGING_ENABLED=true
export JUDO_PLATFORM_CXF_METRICS_ENABLED=true
export JUDO_PLATFORM_METRICS_RETURNED=true

./run-offline.sh


