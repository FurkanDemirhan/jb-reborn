# AOSP 4.2.2 builder: amd64 (via Rosetta), 64-bit packages only — no :i386/multilib on purpose (docs/01, docs/02).
FROM --platform=linux/amd64 ubuntu:14.04
ENV DEBIAN_FRONTEND=noninteractive LC_ALL=C.UTF-8 USE_CCACHE=1 CCACHE_DIR=/ccache
RUN apt-get update -qq && apt-get install -y -qq \
      build-essential gcc-4.6 g++-4.6 gcc-4.7 g++-4.7 make python2.7 python-markdown \
      openjdk-7-jdk git curl zip unzip file flex bison gperf xsltproc libxml2-utils lzop ccache \
      libncurses5-dev libx11-dev libreadline-dev libgl1-mesa-dev zlib1g-dev libssl-dev libswitch-perl bc \
    && rm -rf /var/lib/apt/lists/* \
    && ln -sf /usr/bin/python2.7 /usr/bin/python
# JDK 6 (Zulu) is added once the user approves the download (docs/BUILD-LOG S0.5).
WORKDIR /work/src
