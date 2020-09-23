#!/bin/bash

if [[ $1 == "clean" ]]; then
    (cd ..; mvn clean install)
fi

mvn clean install -P generate-all-itest-models

ITEST_MODELS=$(find target | egrep "-esm\.model$")

function exitOnFail () {
    if [[ $1 -ne 0 ]]; then
        exit $1
    fi
}

for i in $ITEST_MODELS; do
    modelname=$(echo $i | rev | cut -d'/' -f1 | rev | cut -d'-' -f1)
    ./postman-integration-test.sh $modelname
    exitOnFail $?
done
