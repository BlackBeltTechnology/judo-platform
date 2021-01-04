#!/bin/bash

export JUDO_STARTUP_FEATURE=judo-platform-all
export JUDO_PLATFORM_MODEL_PIPELINE=all-in-bundle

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
else
    MAVEN_PREPERATION_PARAMETERS="-P generate-specific-itest-model -D model-name=$1"
fi

echo "Building model(s)..."
mvn clean install  $MAVEN_PREPERATION_PARAMETERS
build_success=$?
if [[ $build_success -ne 0 ]]; then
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

echo "Packaging model(s)..."
mvn install $MAVEN_COPYANDPACKAGE_PARAMETERS
build_success=$?
if [[ $build_success -ne 0 ]]; then
    exit $build_success
fi

VERSION_NUMBER=2.0.1-SNAPSHOT

KARAF_DIR=$CURR_DIR/.karaf
rm -rf $KARAF_DIR
mkdir $KARAF_DIR
mkdir $KARAF_DIR/etc
mkdir $KARAF_DIR/deploy

cp $(find target | egrep "judo-platform-itest[^/]*?\.jar$") $KARAF_DIR/deploy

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
echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \echo -e "\nlog4j2.logger.dao.name = hu.blackbelt.judo.services.dao.rdbms\nlog4j2.logger.dao.level = TRACE\n" >> ./judo-platform-karaf-offline-${VERSION_NUMBER}/etc/org.ops4j.pax.logging.cfg && \
./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/karaf run clean debug)
