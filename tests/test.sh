#!/bin/bash
set -e
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/org/pollhammer/partisplit/StaffDetector.java tests/StaffDetectorTest.java
java -cp "$d" StaffDetectorTest

javac -d "$d" app/src/main/java/org/pollhammer/partisplit/Languages.java tests/LanguageTest.java
java -cp "$d" LanguageTest
