#!/bin/bash

export JUDO_STARTUP_FEATURE=judo-platform-example-northwind-esm
export JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle
export JUDO_PLATFORM_KEYCLOAK_MANAGEMENT_ENABLED=false
export JUDO_PLATFORM_USER_MANAGER_ENABLED=false
export JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=https://sso.judo.technology/auth
export JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY=SAME_EMAIL
export JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET=c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c
export JUDO_PLATFORM_CXF_LOGGING_ENABLED=true
export JUDO_PLATFORM_CXF_METRICS_ENABLED=true


#CURR_DIR=$(pwd)
CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
TEST_DELAY=10
MAX_TRIES=200
RETRY_INTERVAL=1

# Unpack model

if [[ -z "${CI}" ]]; then
  mvn clean install -f $CURR_DIR/pom.xml -P unpack-northwind-esm=model
else
  mvn clean install -f $CURR_DIR/pom.xml -P unpack-northwind-esm=model -s ${WERCKER_ROOT}/.maven.xml
fi

MODEL_FILE=${CURR_DIR}/target/northwind-esm/northwind-esm.model

RUN_DIR=./.karaf
rm -rf ${RUN_DIR}
mkdir ${RUN_DIR}
mkdir ${RUN_DIR}/judo-platform-karaf-offline

# navigate to running directory, extract karaf then start it
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
  cd ${RUN_DIR} && \
  tar xvvzf ${CURR_DIR}/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-*.tar.gz -C ./judo-platform-karaf-offline --strip-components=1 && \
  cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ./judo-platform-karaf-offline/etc && \
   ./judo-platform-karaf-offline/bin/start clean debug \
)

tries=0
response=""

# wait until model is deployed
while [[ $response != "200" ]] && [[ $tries -lt $MAX_TRIES ]]; do
  response="$(curl -s -o /dev/null -w ''%{http_code}'' http://localhost:8181/api-spec/northwind/ExternalUser/swagger.json)"
  echo "Try $tries Response: $response"
  sleep $RETRY_INTERVAL
  ((tries=tries+1))
done

rc=0
if [ $tries -eq $MAX_TRIES ] ; then
  cat ${RUN_DIR}/judo-platform-karaf-offline/data/log/karaf.log
  rc=1
fi

sleep $TEST_DELAY

if [ $rc -eq 0 ] ; then
  echo "Start running tests ..."

  # run tests on model
  if [[ -z "${CI}" ]]; then
    mvn clean install -f $CURR_DIR/pom.xml -P execute-postman-itest
  else
    mvn clean install -f $CURR_DIR/pom.xml -P execute-postman-itest -s ${WERCKER_ROOT}/.maven.xml
  fi
  rc=$?
fi

# navigate to running directory then stop karaf
(cd ${RUN_DIR} && ./judo-platform-karaf-offline/bin/stop)

# To be sure its killed
if [ "$KARAF_PIDS" != "" ]; then
  echo "Killing karaf processes: $KARAF_PIDS"
  kill -9 $KARAF_PIDS
fi

if [ $rc -ne 0 ] ; then
  exit $rc
fi
