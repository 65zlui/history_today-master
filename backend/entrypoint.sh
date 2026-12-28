#!/bin/sh
set -eu

CDS_FLAG=""
if [ -f "/app/application.jsa" ]; then
  CDS_FLAG="-XX:SharedArchiveFile=/app/application.jsa"
fi

case "${JVM_PROFILE:-serverless}" in
  throughput)
    JVM_OPTS="${CDS_FLAG} \
      -XX:+UseG1GC \
      -XX:MaxGCPauseMillis=100 \
      -XX:MaxRAMPercentage=75.0 \
      -XX:+ExitOnOutOfMemoryError \
      -Djava.security.egd=file:/dev/./urandom"
    ;;
  *)
    # Serverless 默认优化：低内存 SerialGC + C1 快速编译 + AppCDS 字节码缓存 + 限制元空间与代码缓存
    JVM_OPTS="${CDS_FLAG} \
      -XX:+UseSerialGC \
      -XX:+TieredCompilation \
      -XX:TieredStopAtLevel=1 \
      -XX:MaxRAMPercentage=70.0 \
      -XX:InitialRAMPercentage=35.0 \
      -XX:MetaspaceSize=64m \
      -XX:MaxMetaspaceSize=128m \
      -XX:ReservedCodeCacheSize=64m \
      -XX:+ExitOnOutOfMemoryError \
      -Djava.security.egd=file:/dev/./urandom"
    ;;
esac

# shellcheck disable=SC2086
exec java ${JVM_OPTS} \
  -Dserver.port="${PORT:-9000}" \
  org.springframework.boot.loader.launch.JarLauncher
