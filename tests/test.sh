#!/bin/bash
set -e
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/at/notensplit/offline/StaffDetector.java tests/StaffDetectorTest.java
java -cp "$d" StaffDetectorTest
