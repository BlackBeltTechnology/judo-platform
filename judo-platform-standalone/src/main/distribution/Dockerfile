# Run it in the directory of the distribution, after the jars of the application were copied to app:
#   docker build -t my-application .
FROM azul/zulu-openjdk-debian:21-jre-latest

# reports need at least one font
RUN apt-get -qq update \
 && apt-get -qq install -y --no-install-recommends fontconfig fonts-dejavu-core > /dev/null \
 && rm -rf /var/lib/apt/lists/*

# docx4j writes temporary fonts to the home directory
ENV LC_ALL=C.UTF-8 HOME=/tmp

# one layer for each part: a new version of the application does not change the libraries
COPY bin /judo/bin
COPY lib /judo/lib
COPY etc /judo/etc
COPY app /judo/app

USER 1000:1000
WORKDIR /tmp
EXPOSE 8181

ENTRYPOINT ["/judo/bin/judo"]
