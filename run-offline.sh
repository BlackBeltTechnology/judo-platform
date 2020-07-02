#!/bin/bash
export EXTRA_JAVA_OPTS=-Dfile.encoding=UTF-8

#(cd ./judo-platform-itest/; mvn clean install -P build-itest-models)
(cd ./judo-platform-itest/; mvn clean install)

VERSION_NUMBER=2.0.1-SNAPSHOT
CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

KARAF_DIR=$CURR_DIR/.karaf
rm -rf $KARAF_DIR # TODO MUST REMOVE IF TASK IS DONE
mkdir $KARAF_DIR
mkdir $KARAF_DIR/etc
mkdir $KARAF_DIR/deploy

MODEL_FILES=$(find ./judo-platform-itest/target/test-classes/ | egrep "[^-]+-esm\.model$") # TODO MUST REMOVE IF TASK IS DONE
cp $MODEL_FILES $KARAF_DIR/deploy # TODO MUST REMOVE IF TASK IS DONE

cp -R $CURR_DIR/judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/
cp -R $CURR_DIR/judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/etc
cp -R $CURR_DIR/override/etc $CURR_DIR/.karaf/etc


RUN_DIR=/tmp/.karaf
rm -rf $RUN_DIR
mkdir $RUN_DIR

MODEL_FILES=$(find $KARAF_DIR/deploy | egrep "[^-]+-esm\.model$")
for i in $MODEL_FILES ; do
    FILE=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'.' -f1 | cut -d'-' -f1)
    notify-send "link for $FILE" "http://localhost:8181/api-spec/$FILE/index.html#"
done

(export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"; export KARAF_BASE=$KARAF_DIR; cd $RUN_DIR && tar xvvzf $CURR_DIR/judo-platform-karaf-offline/target/judo-platform-karaf-offline-${VERSION_NUMBER}.tar.gz && ./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/karaf run clean debug)
