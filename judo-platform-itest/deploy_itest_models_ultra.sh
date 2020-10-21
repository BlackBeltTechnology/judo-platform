#!/bin/bash

if [[ $1 == "clean" ]] || [[ $2 == "clean" ]]; then
    (cd ..; mvn clean install)
fi

CURR_DIR="$(cd "$(dirname "$0")" && pwd)"
REGEXP="[^-]+-esm\.model$"
RETRY_INTERVAL=1
ALLOWED_AVG_DEPLOY_TIME=45 # sec

if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models -P unpack-northwind-esm-model"
else
    if [[ $1 == "northwind" ]]; then
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -P unpack-northwind-esm-model -D model-name=$1"
    else
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    fi
    ALLOWED_AVG_DEPLOY_TIME=180 # sec
fi

./karaf.sh -s
sleep 3
for i in $(ps | egrep "(karaf|java)" | cut -d' ' -f2); do
    kill $i
done

echo "Building model(s)..."
mvn clean install  $MAVEN_PREPERATION_PARAMETERS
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
# echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline/etc/org.ops4j.pax.logging.cfg && \
./judo-platform-karaf-offline/bin/start clean debug)

ITEST_MODEL_FILES=$(find ${RUN_DIR}/judo-platform-karaf-offline/deploy | egrep $REGEXP)
MODEL_NUMBER=$(find ${RUN_DIR}/judo-platform-karaf-offline/deploy | egrep $REGEXP -c)
MAX_TRIES=$((MODEL_NUMBER * ALLOWED_AVG_DEPLOY_TIME / RETRY_INTERVAL))

clear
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
for i in $ITEST_MODEL_FILES; do
    echo "$((count=count+1)). $(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)"
done
echo ">> max wait time is $((MODEL_NUMBER*ALLOWED_AVG_DEPLOY_TIME)) sec"
echo ">> max tries with $RETRY_INTERVAL sec wait between each check is $((MODEL_NUMBER*ALLOWED_AVG_DEPLOY_TIME))"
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
    echo -n "] $((done*100/MODEL_NUMBER))%, $(($MAX_TRIES - $tries)) tries left   "

    ((tries=tries+1))
done
echo ""
sleep 2

rc=0
if [[ $waiting -ne 0 ]]; then
    ./karaf.sh -l
    rc=1
fi

if [[ $rc -eq 0 ]]; then
    echo ""
    if [[ ! -z $1 ]]; then
        echo "Opening swagger..."
        for i in $ITEST_MODEL_FILES; do
            modelName=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)
            modelUrl="http://localhost:8181/api-spec/$modelName/index.html#"
            echo "Model link: $modelUrl"
            if which xdg-open > /dev/null; then
              xdg-open $modelUrl
            elif which gnome-open > /dev/null; then
              gnome-open $modelUrl
            fi
        done
        sleep 1
    else
        for i in $ITEST_MODEL_FILES; do
            echo $(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)
        done
        echo "Example swagger link for deployed model: http://localhost:8181/api-spec/[MODEL_NAME]/index.html#"
    fi
    rc=$?
fi

if [[ $rc -ne 0 ]]; then
    ./karaf.sh -s
    echo ""
    echo "Model deployment is failed. See karaf log above"
    exit $rc
fi
