#!/bin/sh
set -eu

export MAVEN_SKIP_RC=true

if [ -z "${JAVA_HOME:-}" ]; then
  for candidate in \
    /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
    /opt/homebrew/Cellar/openjdk@17/*/libexec/openjdk.jdk/Contents/Home \
    /usr/lib/jvm/java-17-openjdk-amd64 \
    /usr/lib/jvm/java-17-openjdk; do
    if [ -d "$candidate" ]; then
      export JAVA_HOME="$candidate"
      break
    fi
  done
fi

if [ -n "${MAVEN_BIN:-}" ]; then
  mvn_cmd="$MAVEN_BIN"
elif command -v mvn >/dev/null 2>&1; then
  mvn_cmd="$(command -v mvn)"
elif [ -x "/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn" ]; then
  mvn_cmd="/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"
else
  echo "build.sh: 未找到 mvn，请安装 Maven 3.9+，或通过 MAVEN_BIN 指定 mvn 可执行文件" >&2
  exit 127
fi

exec "$mvn_cmd" "$@"
