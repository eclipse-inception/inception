############################################################
#
# Dockerfile to build INCEpTION container images
#
############################################################

FROM eclipse-temurin:25-jre-noble@sha256:e1f573688f5faf6da5726c0edc3a52bfd8b160f512532ba3aa5a37a79d5c9ffb

# Ubuntu archive snapshot (https://snapshot.ubuntu.com) that the packages are upgraded and
# installed from: the released archive frozen at this point in time, so that the same commit always
# builds the same image, and the image gets the Ubuntu security fixes published after the base
# image was built. Move it forward together with the base image digest.
#
# The sources are pointed at the snapshot explicitly: apt's --snapshot option does not cover
# ports.ubuntu.com, which serves arm64, and snapshot.ubuntu.com/ubuntu-ports answers 401. The
# snapshot's /ubuntu tree carries arm64 as well (not documented, but verified 2026-12-21). If the
# snapshot service is down (it has had outages of a few hours), retry the build later.
ARG UBUNTU_SNAPSHOT=20261221T000000Z

LABEL maintainer="INCEpTION Team"

# Define network ports
EXPOSE 8080

# User and group IDs
ENV APP_USER=inception
ENV APP_UID=2000
ENV APP_GROUP=inception
ENV APP_GID=2000

# Language settings
ENV LANG=en_US.UTF-8

# Application settings
ENV JAVA_OPTS=
ENV JAVA_MEM_OPTS=-XX:MaxRAMPercentage=80
ENV APP_ARGS=

# Install application JAR
WORKDIR /opt/inception
COPY @docker.jarfile@ inception-app-standalone.jar
COPY launch.sh .

# Upgrade the packages of the base image and install ours from the archive snapshot
# Make sure INCEpTION is running in en_US.UTF-8 locale
# Set up user, group and home folder permissions
# Set up application data folder
RUN set -ex \
    && export DEBIAN_FRONTEND=noninteractive \
    && sed -i -E "s|^URIs: .*|URIs: https://snapshot.ubuntu.com/ubuntu/${UBUNTU_SNAPSHOT}/|" \
      /etc/apt/sources.list.d/ubuntu.sources \
    && apt-get update \
    && apt-get upgrade -y \
    && apt-get install -y --no-install-recommends locales curl jq \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/* \
    && sed -i -e 's/# en_US.UTF-8 UTF-8/en_US.UTF-8 UTF-8/' /etc/locale.gen \
    && dpkg-reconfigure --frontend=noninteractive locales \
    && update-locale LANG=en_US.UTF-8 \
    && groupadd -g ${APP_GID} ${APP_GROUP} \
    && useradd \
      -d /opt/inception  \
      -s /bin/bash  \
      -g ${APP_GROUP} -u ${APP_UID} ${APP_USER} \
    && chown -R ${APP_USER}:${APP_GROUP} /opt/inception \
    && chmod +x launch.sh \
    && mkdir /export

VOLUME /export
VOLUME /tmp
VOLUME /var/log

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD ["sh", "-c", "curl -sf http://localhost:8080/actuator/health | jq -e '.status==\"UP\"' || exit 1"]

# Launch application
CMD ["sh", "-c", "/opt/inception/launch.sh java ${JAVA_MEM_OPTS} ${JAVA_OPTS} -XX:-UseBASE64Intrinsics --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Djava.awt.headless=true -Dinception.home=/export -jar inception-app-standalone.jar ${APP_ARGS}"]
