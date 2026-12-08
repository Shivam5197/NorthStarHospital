#!/bin/sh
# Brings Northstar HMS back after a sandbox revive. Idempotent. Returns immediately.
if curl -sf -o /dev/null --max-time 2 http://127.0.0.1:8080/login; then
  exit 0
fi
mkdir -p /tmp/hms-logs /tmp/hms-data
(
  cd /workspace/hms || exit 1
  JAR=target/hospital-management-system-1.0.0.jar
  if [ ! -f "$JAR" ] || [ pom.xml -nt "$JAR" ] || [ -n "$(find src -newer "$JAR" -print -quit)" ]; then
    /workspace/tools/mvn -q -DskipTests package || exit 1
  fi
  exec java -jar "$JAR"
) > /tmp/hms-logs/app.log 2>&1 &
exit 0
