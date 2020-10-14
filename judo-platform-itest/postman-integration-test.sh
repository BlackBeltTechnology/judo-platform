#!/bin/bash

if [[ $1 == "clean" ]] || [[ $2 == "clean" ]]; then
    (cd ..; mvn clean install)
fi

CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
REGEXP="[^-]+-esm\.model$"
RETRY_INTERVAL=3
ALLOWED_AVG_DEPLOY_TIME=45 # sec

if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models"
    # MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models -P unpack-northwind-esm-model" TODO re-enable once it's working (package.json, too)
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-all-postman-itests"
else
    if [[ $1 == "northwind" ]]; then
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -P unpack-northwind-esm-model -D model-name=$1"
        exit -1 # TODO re-enable once it's working (package.json, too)
    else
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    fi
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-specific-postman-itest -D model-name=$1"
    ALLOWED_AVG_DEPLOY_TIME=180 # sec
fi

if [[ -z "${CI}" ]]; then
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS
else
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
fi
build_success=$?
if [[ $build_success -ne 0 ]]; then
    exit $build_success
fi

ITEST_MODEL_FILES=$(find ${CURR_DIR}/target | egrep $REGEXP)

RUN_DIR=./.karaf
rm -rf ${RUN_DIR}
mkdir ${RUN_DIR}
mkdir ${RUN_DIR}/judo-platform-karaf-offline

# navigate to running directory, extract karaf then start it
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
    cd ${RUN_DIR} && \
    tar xvvzf ${CURR_DIR}/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-*.tar.gz -C ./judo-platform-karaf-offline --strip-components=1 && \
    cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ./judo-platform-karaf-offline/etc && \
    cp ${ITEST_MODEL_FILES} ./judo-platform-karaf-offline/deploy && \
    echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \
    ./judo-platform-karaf-offline/bin/start clean debug)

ITEST_MODEL_FILES=$(find ${RUN_DIR}/judo-platform-karaf-offline/deploy | egrep $REGEXP)
MODEL_NUMBER=$(find ${RUN_DIR}/judo-platform-karaf-offline/deploy | egrep $REGEXP -c)
MAX_TRIES=$((MODEL_NUMBER * $ALLOWED_AVG_DEPLOY_TIME / RETRY_INTERVAL))

echo "##    ##    ##       ########  ######## ########  ##        #######  ##    ##       ##    ##    ##"
echo " ##    ##    ##      ##     ## ##       ##     ## ##       ##     ##  ##  ##       ##    ##    ##"
echo "  ##    ##    ##     ##     ## ##       ##     ## ##       ##     ##   ####       ##    ##    ##"
echo "   ##    ##    ##    ##     ## ######   ########  ##       ##     ##    ##       ##    ##    ##"
echo "  ##    ##    ##     ##     ## ##       ##        ##       ##     ##    ##        ##    ##    ##"
echo " ##    ##    ##      ##     ## ##       ##        ##       ##     ##    ##         ##    ##    ##"
echo "##    ##    ##       ########  ######## ##        ########  #######     ##          ##    ##    ##"

tries=1
done=0
waiting=1
for i in $ITEST_MODEL_FILES; do
    echo $(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)
done
echo -n "loading..."
while [[ $waiting -ne 0 ]] && [[ $tries -le $MAX_TRIES ]]; do
    sleep $RETRY_INTERVAL

    waiting=0
    done=0
    for i in $ITEST_MODEL_FILES; do
        modelName=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)
        response="$(curl -s -o /dev/null -w ''%{http_code}'' http://localhost:8181/api-spec/$modelName/index.html#)"
        if [[ $response == "200" ]]; then
            ((done=done+1))
        else
            ((waiting=waiting+1))
        fi
    done

    echo -ne "\r["
    for i in $(seq $done); do
        echo -n "#"
    done
    for i in $(seq $waiting); do
        echo -n " "
    done
    echo -n "] $(python -c "print(\"{:.2f}\".format($done./$MODEL_NUMBER*100))")%, $(($MAX_TRIES - $tries)) tries left   "

    ((tries=tries+1))
done
echo ""
sleep 2

rc=0
if [[ $waiting -ne 0 ]]; then
    cat ${RUN_DIR}/judo-platform-karaf-offline/data/log/karaf.log
    rc=1
fi

if [[ $rc -eq 0 ]]; then
    echo ""
    echo ""
    echo "##    ##    ##       #### ######## ########  ######  ########       ##    ##    ##"
    echo " ##    ##    ##       ##     ##    ##       ##    ##    ##         ##    ##    ##"
    echo "  ##    ##    ##      ##     ##    ##       ##          ##        ##    ##    ##"
    echo "   ##    ##    ##     ##     ##    ######    ######     ##       ##    ##    ##"
    echo "  ##    ##    ##      ##     ##    ##             ##    ##        ##    ##    ##"
    echo " ##    ##    ##       ##     ##    ##       ##    ##    ##         ##    ##    ##"
    echo "##    ##    ##       ####    ##    ########  ######     ##          ##    ##    ##"
    echo "Start running tests..."

    # run tests on model
    if [[ -z "${CI}" ]]; then
        mvn clean install -f $CURR_DIR/pom.xml $MAVEN_EXECUTION_PARAMETERS
    else
        mvn clean install -f $CURR_DIR/pom.xml $MAVEN_EXECUTION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
    fi
    rc=$?
fi

# navigate to running directory then stop karaf
(cd ${RUN_DIR} && ./judo-platform-karaf-offline/bin/stop)

if [[ $rc -ne 0 ]]; then
    exit $rc
fi
