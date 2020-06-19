#!/bin/bash
docker stop judo-platform || true && docker rm judo-platform || true
docker rm judo-platform
docker load --input ./target/jib-image.tar
docker run --name judo-platform -d -p 8181:8181 judo-platform
docker logs -f judo-platform
docker stop judo-platform
docker rm judo-platform