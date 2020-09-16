#!/bin/bash

export EXTRA_JAVA_OPTS=-Dfile.encoding=UTF-8

function moveToDeploy () {
    MODEL_JAR_NAME=$(find $CURR_DIR/target | egrep $JAR_REGEXP | rev | cut -d'/' -f1 | rev)
    (cd $CURR_DIR/target; mv $MODEL_JAR_NAME "$1.jar")
    cp $(find $CURR_DIR/target | egrep "$1.jar") $KARAF_DIR/deploy
}

function catchError () {
    if [[ $1 -ne 0 ]]; then
        exit $1
    fi
}

if [[ $1 == "clean" ]] || [[ $2 == "clean" ]]; then
    (cd ..; mvn clean install)
fi

CURR_DIR=$(cd $(dirname ${BASH_SOURCE[0]}) && pwd)
REGEXP="/[^-]+-esm\.model$"

KARAF_DIR=$CURR_DIR/.karaf
rm -rf $KARAF_DIR
mkdir $KARAF_DIR
mkdir $KARAF_DIR/etc
mkdir $KARAF_DIR/deploy


JAR_REGEXP="target/judo-platform-itest.*?\.jar$"
if [[ -z $1 ]] || [[ $1 == "clean" ]]; then
    mvn clean install -P generate-all-itest-models
    catchError $?
    MODEL_FILES=$(find $CURR_DIR/target/test-classes | egrep $REGEXP)
    for i in $MODEL_FILES; do
        modelName=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'.' -f1 | cut -d'-' -f1)
        mvn clean install -P generate-specific-itest-model -D model-name=$modelName
        catchError $?
        mvn install -P tatami -D model-name=$modelName
        catchError $?
        moveToDeploy $modelName
    done
    mvn clean install -P unpack-northwind-esm=model
    catchError $?
    mvn install -P tatami -D model-name=northwind
    catchError $?
    moveToDeploy "northwind"
else
    if [[ $1 == "northwind" ]]; then
        mvn clean install -P unpack-northwind-esm=model
        catchError $?
        mvn install -P tatami -D model-name=northwind
        catchError $?
        moveToDeploy "northwind"
    else
        mvn clean install -P generate-specific-itest-model -D model-name=$1
        catchError $?
        mvn install -P tatami -D model-name=$1
        catchError $?
        moveToDeploy $1
    fi
fi

cp -R $CURR_DIR/../judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/
cp -R $CURR_DIR/../judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/etc
cp -R $CURR_DIR/../override/etc $CURR_DIR/.karaf/etc

RUN_DIR=/tmp/.karaf
rm -rf $RUN_DIR
mkdir $RUN_DIR

VERSION_NUMBER=2.0.1-SNAPSHOT
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
export KARAF_BASE=$KARAF_DIR &&
export JUDO_STARTUP_FEATURE=judo-platform-prototype-bundle-deployer-inmemory-keycloak &&
cd $RUN_DIR &&
tar xvvzf $CURR_DIR/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-${VERSION_NUMBER}.tar.gz &&
# echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \
./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/karaf run clean debug)
