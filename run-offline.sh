#!/bin/bash
export EXTRA_JAVA_OPTS=-Dfile.encoding=UTF-8

CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

KARAF_DIR=$CURR_DIR/.karaf
mkdir $KARAF_DIR
mkdir $KARAF_DIR/etc
mkdir $KARAF_DIR/deploy

cp -R $CURR_DIR/offline/target/assembly/etc/ $CURR_DIR/.karaf/etc

RUN_DIR=/tmp/.karaf
rm -rf $RUN_DIR
mkdir $RUN_DIR



(export KARAF_BASE=$KARAF_DIR; cd $RUN_DIR && tar xvvzf $CURR_DIR/offline/target/offline-2.0.0-SNAPSHOT.tar.gz && ./offline-2.0.0-SNAPSHOT/bin/karaf clean debug)
