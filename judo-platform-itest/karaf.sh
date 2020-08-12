#!/bin/bash

if [[ -z $1 ]] || [[ $1 == "--help" ]] || [[ $1 == "--h" ]] || [[ $1 == "-?" ]]; then
    echo "Usage: ./karaf.sh [OPTION]"
    echo "OPTIONS"
    echo "    -l, -log   show karaf log"
    echo "    -s, -stop  stop running karaf"
elif [[ $1 == "-l" ]] || [[ $1 == "-log" ]]; then
    echo "printing log"
    cat ./.karaf/judo-platform-karaf-offline/data/log/karaf.log
elif [[ $1 == "-s" ]] || [[ $1 == "-stop" ]]; then
    echo "Stopping karaf"
    (cd ./.karaf && ./judo-platform-karaf-offline/bin/stop)
else
    echo "Unknown selector"
    echo "Usage: ./karaf.sh [OPTION]"
    echo "OPTIONS"
    echo "    -l, -log   show karaf log"
    echo "    -s, -stop  stop running karaf"
fi
