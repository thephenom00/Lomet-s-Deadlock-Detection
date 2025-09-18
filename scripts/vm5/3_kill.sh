#!/bin/bash

PORT=2015

PID=$(lsof -t -i :"$PORT")

if [ -z "$PID" ]; then
  echo "No process found running on port $PORT."
  exit 0
fi

echo "Found process running on port $PORT with PID: $PID"

kill -9 "$PID"
if [ $? -eq 0 ]; then
  echo "Successfully killed process with PID: $PID"
else
  echo "Failed to kill process with PID: $PID"
  exit 1
fi
