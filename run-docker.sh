#!/bin/bash

PROJECT_VERSION=$(mvn org.apache.maven.plugins:maven-help-plugin:3.2.0:evaluate -Dexpression=project.version -q -DforceStdout)
CURR_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

KARAF_DIR=$CURR_DIR/.karaf
rm -rf $KARAF_DIR/data
mkdir -p $KARAF_DIR/deploy
mkdir -p $KARAF_DIR/data

docker stop judo-platform || true && docker rm judo-platform || true
docker load --input judo-platform-docker/target/judo-platform-docker-${PROJECT_VERSION}_docker_image.tar

docker run --name judo-platform -d -p 8181:8181 \
  -v ${CURR_DIR}/.karaf/data:/judo-platform/data \
  -v ${CURR_DIR}/.karaf/deploy:/judo-platform/deploy \
  judo-platform:latest

docker logs -f judo-platform
docker stop judo-platform
docker rm judo-platform
