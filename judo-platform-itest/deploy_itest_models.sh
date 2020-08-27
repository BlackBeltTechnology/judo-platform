#!/bin/bash

export EXTRA_JAVA_OPTS=-Dfile.encoding=UTF-8

CURR_DIR=$(cd $(dirname ${BASH_SOURCE[0]}) && pwd)
REGEXP="/[^-]+-esm\.model$"

if [[ -z $1 ]]; then
    MAVEN_PREPERATION_PARAMETERS="-P generate-all-itest-models -P unpack-northwind-esm=model"
else
    if  [[ $1 == "northwind" ]] || [[ $1 == "Northwind" ]]; then
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -P unpack-northwind-esm=model -D model-name=$1"
    else
        MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
    fi
fi

echo "Building model(s)..."
(mvn clean install -l itest_build.log $MAVEN_PREPERATION_PARAMETERS)
SUCCESS=$(cat itest_build.log | grep -c "BUILD SUCCESS")

if [[ $SUCCESS -eq 1 ]] ; then
    VERSION_NUMBER=2.0.1-SNAPSHOT

    KARAF_DIR=$CURR_DIR/.karaf
    rm -rf $KARAF_DIR
    mkdir $KARAF_DIR
    mkdir $KARAF_DIR/etc
    mkdir $KARAF_DIR/deploy

    MODEL_FILES=$(find target | egrep $REGEXP)
    cp $MODEL_FILES $KARAF_DIR/deploy

    cp -R $CURR_DIR/../judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/
    cp -R $CURR_DIR/../judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/etc
    cp -R $CURR_DIR/../override/etc $CURR_DIR/.karaf/etc

    RUN_DIR=/tmp/.karaf
    rm -rf $RUN_DIR
    mkdir $RUN_DIR

    (export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; \
    export KARAF_BASE=$KARAF_DIR; \
    cd $RUN_DIR &&
        tar xvvzf $CURR_DIR/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-${VERSION_NUMBER}.tar.gz &&
#        echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \
        ./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/karaf run clean debug)
else
    cat itest_build.log
fi
