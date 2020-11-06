#!/bin/bash

start_time=$(date | cut -d" " -f5)

export JUDO_STARTUP_FEATURE=judo-platform-all
export JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle

# 1: time, 2: col
function cutTime () {
    echo $1 | cut -d":" -f$2
}

function buildTime () {
    end_time=$(date | cut -d" " -f5)
    sh=$(cutTime $start_time 1)
    sm=$(cutTime $start_time 2)
    ss=$(cutTime $start_time 3)
    eh=$(cutTime $end_time 1)
    em=$(cutTime $end_time 2)
    es=$(cutTime $end_time 3)

    sSec=$((sh*60*60+sm*60+ss))
    eSec=$((eh*60*60+em*60+es))

    # TODO print formatted time
    echo "====================="
    echo "Itest time: $((eSec-sSec)) sec"
    echo "====================="
}

# 1: path
function extractModelName () {
    echo $1 | rev | cut -d'/' -f1 | rev | cut -d'-' -f1
}

if [[ $1 == "clean" ]] || [[ $2 == "clean" ]]; then
    (cd ..; mvn clean install)
fi

CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
REGEXP="[^-]+-esm\.model$"
RETRY_INTERVAL=3
ALLOWED_AVG_DEPLOY_TIME=20 # sec

if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models"
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-all-postman-itests"
else
    MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    MAVEN_EXECUTION_PARAMETERS="-P prepare-postman-itests -P run-specific-postman-itest -D model-name=$1"
fi

if [[ -z "${CI}" ]]; then
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS
else
    mvn clean install -f $CURR_DIR/pom.xml $MAVEN_PREPERATION_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
fi
build_success=$?
if [[ $build_success -ne 0 ]]; then
    buildTime
    exit $build_success
fi

if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    MODEL_FILES=$(find target/test-classes/model | egrep $REGEXP)
    model_names_list=""
    for i in $MODEL_FILES; do
        model_names_list="${model_names_list}name=$(extractModelName $i),"
    done
    model_names_list=$(echo ${model_names_list::-1})
    MAVEN_COPYANDPACKAGE_PARAMETERS="-Pcopy-and-package -Dmodel-names-list=$model_names_list"
else
    MAVEN_COPYANDPACKAGE_PARAMETERS="-Pcopy-and-package -Dmodel-names-list=name=$1"
fi

if [[ -z "${CI}" ]]; then
    mvn install -f $CURR_DIR/pom.xml $MAVEN_COPYANDPACKAGE_PARAMETERS
else
    mvn install -f $CURR_DIR/pom.xml $MAVEN_COPYANDPACKAGE_PARAMETERS -s ${WERCKER_ROOT}/.maven.xml
fi
build_success=$?
if [[ $build_success -ne 0 ]]; then
    buildTime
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
    echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \
    ./judo-platform-karaf-offline/bin/start clean debug)

ESM_MODEL_FILES=$(find ${CURR_DIR}/target/test-classes/model | egrep $REGEXP | sort)
MODEL_NUMBER=$(find ${CURR_DIR}/target/test-classes/model | egrep $REGEXP -c)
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
count=0
unit=5
units=$((100/unit))
goBack=$((MODEL_NUMBER+3))
for i in $ESM_MODEL_FILES; do
    echo "   $((count=count+1)). $(extractModelName $i)"
done
echo ">> max wait: $((MODEL_NUMBER*ALLOWED_AVG_DEPLOY_TIME)) sec"
echo ">> max tries: $MAX_TRIES"
echo ">> retry interval: $RETRY_INTERVAL sec"
echo -n "loading..."
while [[ $waiting -ne 0 ]] && [[ $tries -le $MAX_TRIES ]]; do
    sleep $RETRY_INTERVAL

    echo -ne "\033[${goBack}A\r"

    waiting=0
    done=0
    for i in $ESM_MODEL_FILES; do
        modelName=$(extractModelName $i)
        response="$(curl -s -o /dev/null -w ''%{http_code}'' http://localhost:8181/api-spec/$modelName/index.html#)"
        if [[ $response == "200" ]]; then
            ((done=done+1))
            echo -e " \u2713" # checkmark
        else
            ((waiting=waiting+1))
            echo "  "
        fi
    done
    echo ""
    echo ""
    echo ""

    percentage=$((done*100/MODEL_NUMBER))
    progress=$((percentage/5))
    echo -ne "["
    for i in $(seq $progress); do
        echo -n "="
    done
    for i in $(seq $((units-progress))); do
        echo -n " "
    done
    echo -n "] $percentage%, $(($MAX_TRIES - $tries)) tries left   "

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

buildTime
if [[ $rc -ne 0 ]]; then
    exit $rc
fi
