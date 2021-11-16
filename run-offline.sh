#!/bin/bash

# RDBMS SQL Dialects - hsqldb, postgresql
# export JUDO_PLATFORM_RDBMS_DIALECT=postgresql

# RDBMS Db Host
# export JUDO_PLATFORM_RDBMS_DB_HOST=localhost

# RDBMS Db Port
# export JUDO_PLATFORM_RDBMS_DB_PORT=

# RDBMS Database name
# export JUDO_PLATFORM_RDBMS_DB_DATABASE=judo

# RDBMS user
# export JUDO_PLATFORM_RDBMS_DB_USER=judo

# RDBMS password
# export JUDO_PLATFORM_RDBMS_DB_PASSWORD=judo

# RDBMS XA supported  - true, false)
# export JUDO_PLATFORM_RDBMS_DB_XA=false

# RDBMS Connection pooler - hikari, dbcp2, transx
# export JUDO_PLATFORM_RDBMS_DB_POOL=hikari


export EXTRA_JAVA_OPTS=-Dfile.encoding=UTF-8

VERSION_NUMBER=2.0.1-SNAPSHOT
CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

KARAF_DIR=$CURR_DIR/.karaf
mkdir $KARAF_DIR
mkdir $KARAF_DIR/etc
mkdir $KARAF_DIR/deploy

cp -R $CURR_DIR/judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/
cp -R $CURR_DIR/judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/etc
cp -R $CURR_DIR/override/etc $CURR_DIR/.karaf/
cp -R $CURR_DIR/override/etc $CURR_DIR/.karaf/etc

RUN_DIR=/tmp/.karaf
rm -rf $RUN_DIR
mkdir $RUN_DIR

(export KARAF_DEBUG=true; export EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 -Dorg.jooq.no-logo=true"; export KARAF_BASE=$KARAF_DIR; cd $RUN_DIR && tar xvvzf $CURR_DIR/judo-platform-karaf-offline/target/judo-platform-karaf-offline-${VERSION_NUMBER}.tar.gz && ./judo-platform-karaf-offline-${VERSION_NUMBER}/bin/karaf run clean debug)
