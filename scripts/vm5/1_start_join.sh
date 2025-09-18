#!/bin/bash

cd ../../ || exit 1
mvn clean
mvn package

JAR_PATH="./target/dsva-semestral-1.0-SNAPSHOT-jar-with-dependencies.jar"

java -cp "$JAR_PATH" v2.process.Process Process5 192.168.64.13 2015 < /dev/tty &

sleep 5

curl "http://localhost:7015/join/192.168.64.8/2011"

wait
