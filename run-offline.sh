#!/bin/bash
CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
RUN_DIR=$CURR_DIR/.karaf
rm -rf $RUN_DIR
mkdir $RUN_DIR

(cd $RUN_DIR && tar xvvzf $CURR_DIR/offline/target/offline-2.0.0-SNAPSHOT.tar.gz && ./offline-2.0.0-SNAPSHOT/bin/karaf)
