# Throwaway Phase-0 image (amd64 via Rosetta). The real builder image comes in Phase 1.
FROM --platform=linux/amd64 ubuntu:14.04
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update -qq && apt-get install -y -qq build-essential gcc-4.6 g++-4.6 gcc-4.7 g++-4.7 python2.7 openjdk-7-jdk file && rm -rf /var/lib/apt/lists/*
