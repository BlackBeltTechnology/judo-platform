#!/bin/bash

export JUDO_STARTUP_FEATURE=judo-platform-all
export JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle

export JUDO_PLATFORM_KEYCLOAK_MANAGEMENT_ENABLED=false
export JUDO_PLATFORM_USER_MANAGER_ENABLED=false
export JUDO_PLATFORM_KEYCLOAK_AUTH_SERVER_URL=https://sso.judo.technology/auth
export JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY=SAME_EMAIL
export JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET=c85830cff937442bf5993cb8f6279122cf619685802557db881c8a16825c92b33474697015ae9c50fd441c9d950d2f4c70b2ec01c17e218c93625a456997ce4c
export JUDO_PLATFORM_CXF_LOGGING_ENABLED=true
export JUDO_PLATFORM_CXF_METRICS_ENABLED=true

# 1: path
function extractModelName () {
    echo $1 | rev | cut -d'/' -f1 | rev | cut -d'-' -f1
}

CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
REGEXP="[^-]+-esm\.model$"

if [[ $1 == "clean" ]] || [[ $2 == "clean" ]]; then
    cd $CURR_DIR/..
    mvn clean install
    exit_code=$?
    if [[ $exit_code -ne 0 ]]; then
        echo "parent clean install failed"
        exit $exit_code
    fi
    cd $CURR_DIR
fi

if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models"
    MAVEN_EXECUTION_PARAMETERS="-P run-all-postman-itests"
else
    MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    MAVEN_EXECUTION_PARAMETERS="-P run-specific-postman-itest -D model-name=$1"
fi

echo "Building model(s)..."
if [[ -z "${CI}" ]]; then
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS
else
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
fi
build_success=$?
if [[ $build_success -ne 0 ]]; then
    exit $build_success
fi

ESM_MODEL_FILES=$(find ${CURR_DIR}/target/test-classes/model | egrep $REGEXP | sort)
MODEL_NUMBER=$(find ${CURR_DIR}/target/test-classes/model | egrep $REGEXP -c)
if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    model_names_list=""
    for i in $ESM_MODEL_FILES; do
        model_names_list="${model_names_list}name=$(extractModelName $i),"
    done
    model_names_list=$(echo ${model_names_list::-1})
    MAVEN_COPYANDPACKAGE_PARAMETERS="-Pcopy-and-package -Dmodel-names-list=$model_names_list"
else
    MAVEN_COPYANDPACKAGE_PARAMETERS="-Pcopy-and-package -Dmodel-names-list=name=$1"
fi

echo "Packaging model(s)..."
if [[ -z "${CI}" ]]; then
    mvn install -f $CURR_DIR/pom.xml $MAVEN_COPYANDPACKAGE_PARAMETERS
else
    mvn install -f $CURR_DIR/pom.xml $MAVEN_COPYANDPACKAGE_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
fi
build_success=$?
if [[ $build_success -ne 0 ]]; then
    exit $build_success
fi

RUN_DIR=./.karaf
rm -rf ${RUN_DIR}
mkdir ${RUN_DIR}
mkdir ${RUN_DIR}/judo-platform-karaf-offline

# navigate to running directory, extract karaf then start it
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
    cd ${RUN_DIR} && \
    tar xvvzf ${CURR_DIR}/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-*.tar.gz -C ./judo-platform-karaf-offline --strip-components=1 && \
    cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ./judo-platform-karaf-offline/etc && \
    cp $(find ${CURR_DIR}/target | egrep "judo-platform-itest[^/]*?\.jar$") ./judo-platform-karaf-offline/deploy && \
    echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = INFO\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \
    echo -e "\nlog4j2.logger.dispatcher.name = hu.blackbelt.judo.services.dispatcher\nlog4j2.logger.dispatcher.level = INFO\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \
    ./judo-platform-karaf-offline/bin/start clean debug)


echo "##    ##    ##       ########  ######## ########  ##        #######  ##    ##       ##    ##    ##"
echo " ##    ##    ##      ##     ## ##       ##     ## ##       ##     ##  ##  ##       ##    ##    ##"
echo "  ##    ##    ##     ##     ## ##       ##     ## ##       ##     ##   ####       ##    ##    ##"
echo "   ##    ##    ##    ##     ## ######   ########  ##       ##     ##    ##       ##    ##    ##"
echo "  ##    ##    ##     ##     ## ##       ##        ##       ##     ##    ##        ##    ##    ##"
echo " ##    ##    ##      ##     ## ##       ##        ##       ##     ##    ##         ##    ##    ##"
echo "##    ##    ##       ########  ######## ##        ########  #######     ##          ##    ##    ##"

MAX_TRIES=60

tries=1
done=0
waiting=1
count=0
for i in $ESM_MODEL_FILES; do
    echo " $((count=count+1)). $(extractModelName $i)"
done
echo ">> max tries: $MAX_TRIES"
echo -ne "loading...\r"
while [[ $waiting -ne 0 ]] && [[ $tries -le $MAX_TRIES ]]; do
    sleep 1

    waiting=0
    done=0
    for i in $ESM_MODEL_FILES; do
        response="$(curl -s -o /dev/null -w ''%{http_code}'' http://localhost:8181/api-spec/$(extractModelName $i)/index.html#)"
        if [[ $response == "200" ]]; then
            ((done=done+1))
        else
            ((waiting=waiting+1))
        fi
    done

    echo -ne "deploying models... $(($MAX_TRIES - $tries)) tries left  \r"
    if [[ $waiting -eq 0 ]]; then
        echo ""
        echo "done"
    fi

    ((tries=tries+1))
done

rc=0
if [[ $waiting -ne 0 ]]; then
    cat ${RUN_DIR}/judo-platform-karaf-offline/data/log/karaf.log
    rc=1
fi

if [[ $rc -eq 0 ]]; then
    echo ""
    if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
        startup_delay=15
        for i in $(seq $startup_delay); do
            echo -ne "waiting for proper startup: $(($startup_delay-i)) \r"
            sleep 1
        done
    fi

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

sleep 5
KARAF_PIDS=`ps -aef | grep karaf | grep -v kill-karafs |  grep -v grep | awk -F" " {'print $2'}`

# To be sure its killed
if [ "$KARAF_PIDS" != "" ]; then
  echo "Killing karaf processes: $KARAF_PIDS"
  kill -9 $KARAF_PIDS
fi


if [[ $rc -ne 0 ]]; then
    exit $rc
fi
