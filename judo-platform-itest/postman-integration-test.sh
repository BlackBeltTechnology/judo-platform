#!/bin/bash

CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
MAX_TRIES=40
RETRY_INTERVAL=3
REGEXP="[^-]+-esm\.model$"

if [[ -z $1 ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models"
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-all-postman-itests"
else
    MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-specific-postman-itest -D model-name=$1"
fi

if [[ -z "${CI}" ]]; then
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS
#    mvn clean install -f $CURR_DIR/pom.xml -P unpack-northwind-esm=model
else
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
#    mvn clean install -f $CURR_DIR/pom.xml -P unpack-northwind-esm=model -s ${WERCKER_ROOT}/.maven.xml
fi

MODEL_FILE=${CURR_DIR}/target/northwind-esm/northwind-esm.model
ITEST_MODEL_FILES=$(find ${CURR_DIR}/target/test-classes | egrep $REGEXP)

RUN_DIR=./.karaf
rm -rf ${RUN_DIR}
mkdir ${RUN_DIR}
mkdir ${RUN_DIR}/judo-platform-karaf-offline

# navigate to running directory, extract karaf then start it
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
    cd ${RUN_DIR} && \
    tar xvvzf ${CURR_DIR}/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-*.tar.gz -C ./judo-platform-karaf-offline --strip-components=1 && \
    cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ./judo-platform-karaf-offline/etc && \
#    cp ${MODEL_FILE} ./judo-platform-karaf-offline/deploy && \
    cp ${ITEST_MODEL_FILES} ./judo-platform-karaf-offline/deploy && \
    ./judo-platform-karaf-offline/bin/start clean)

tries=1
allDone=1

ITEST_MODEL_FILES=$(find ${RUN_DIR}/judo-platform-karaf-offline/deploy | egrep $REGEXP)
# wait until all models are deployed
while [[ $allDone -ne 0 ]] && [[ $tries -le $MAX_TRIES ]]; do
    allDone=0
    echo "Try #$tries:"
    for i in $ITEST_MODEL_FILES; do
        modelName=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'.' -f1 | cut -d'-' -f1)
        response="$(curl -s -o /dev/null -w ''%{http_code}'' http://localhost:8181/api-spec/$modelName/AccessPoint/swagger.json)"
        echo "  $response | $modelName"
        if [[ $response != "200" ]]; then
            ((allDone=allDone+1))
        fi
    done
    echo ""
    sleep $RETRY_INTERVAL
    ((tries=tries+1))
done

rc=0
if [[ $tries -eq $MAX_TRIES ]]; then
    cat ${RUN_DIR}/judo-platform-karaf-offline/data/log/karaf.log
    rc=1
fi

if [[ $rc -eq 0 ]] ; then
    echo "Start running tests ..."

    # run tests on model
    if [[ -z "${CI}" ]]; then
        mvn clean install -f $CURR_DIR/pom.xml $MAVEN_EXECUTION_PARAMETERS
#        mvn clean install -f $CURR_DIR/pom.xml -P run-all-postman-itests
    else
        mvn clean install -f $CURR_DIR/pom.xml $MAVEN_EXECUTION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
#        mvn clean install -f $CURR_DIR/pom.xml -P run-all-postman-itests -s ${WERCKER_ROOT}/.maven.xml
    fi
    rc=$?
fi

# navigate to running directory then stop karaf
(cd ${RUN_DIR} && ./judo-platform-karaf-offline/bin/stop)

if [[ $rc -ne 0 ]]; then
    exit $rc
fi
