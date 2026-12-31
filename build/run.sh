#!/bin/bash

CONFIG="/etc/student-api/student-api.conf"

if [ -f "$CONFIG" ]; then
    source "$CONFIG"
fi

exec /usr/bin/java -jar /usr/lib/student-api/student-api.jar "$STUDENT_FILE" "$PORT"