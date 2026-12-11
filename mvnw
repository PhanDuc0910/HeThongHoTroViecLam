#!/usr/bin/env sh
set -eu

MAVEN_VERSION="3.9.9"
MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip"
WRAPPER_DIR="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MAVEN_HOME="${WRAPPER_DIR}/apache-maven-${MAVEN_VERSION}"
MVN_BIN="${MAVEN_HOME}/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  echo "[mvnw] Downloading Apache Maven ${MAVEN_VERSION}..."
  mkdir -p "$WRAPPER_DIR"
  ZIP_FILE="${WRAPPER_DIR}/apache-maven-${MAVEN_VERSION}-bin.zip"
  curl -fsSL "$MAVEN_URL" -o "$ZIP_FILE"
  unzip -q -o "$ZIP_FILE" -d "$WRAPPER_DIR"
  rm -f "$ZIP_FILE"
  chmod +x "$MVN_BIN"
fi

exec "$MVN_BIN" "$@"
