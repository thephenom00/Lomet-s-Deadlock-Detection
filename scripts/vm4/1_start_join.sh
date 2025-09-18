#!/bin/bash

cd ../../ || exit 1
mvn clean
mvn package

JAR_PATH="./target/dsva-semestral-1.0-SNAPSHOT-jar-with-dependencies.jar"

java -cp "$JAR_PATH" v2.process.Process Process4 192.168.64.12 2014 < /dev/tty &

sleep 5

curl "http://localhost:7014/join/192.168.64.8/2011"

wait
