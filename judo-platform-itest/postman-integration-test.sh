#!/bin/bash

VERSION_NUMBER=2.0.1-SNAPSHOT
CURR_DIR=$(pwd)

KARAF_DIR=${CURR_DIR}/.karaf
rm -rf ${KARAF_DIR}
mkdir -p ${KARAF_DIR}/etc
mkdir ${KARAF_DIR}/deploy

declare -a MODEL_FILES=(
./entity_attributes.model
./entity_uniassoc_cardinality.model
./entity_biassoc_cardinality.model
./entity_assoc_crud.model
) &&

for i in "${MODEL_FILES[@]}"
do
  echo $i
  cp $i ${KARAF_DIR}/deploy
done


cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ${CURR_DIR}/.karaf/
cp -R ${CURR_DIR}/../judo-platform-karaf-offline/target/assembly/etc/ ${CURR_DIR}/.karaf/etc

RUN_DIR=/tmp/.karaf
rm -rf ${RUN_DIR}
mkdir ${RUN_DIR}

export KARAF_BASE=${KARAF_DIR}

# navigate to running directory, extract karaf then start it
(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; cd ${RUN_DIR} && tar xvvzf ${CURR_DIR}/../judo-platform-karaf-offline/target/judo-platform-karaf-offline-${VERSION_NUMBER}.tar.gz && ./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/start clean)

# wait until model is deployed
# if model is too "big" this time should be increased
if [[ -z "$1" ]]
then
    SLEEP_TIME=30
else
    SLEEP_TIME=${1}
fi

echo "Wait ${SLEEP_TIME} seconds to deploy model ..."
sleep ${SLEEP_TIME}
echo "Start running tests ..."

# run tests on model
mvn clean install

# navitage to running directory then stop karaf
(cd ${RUN_DIR} && ./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/stop)
