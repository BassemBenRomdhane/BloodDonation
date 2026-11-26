#!/bin/sh
# Starts every service in the background (logs in ./logs). Run "mvn clean install -DskipTests" once before.
mkdir -p logs
run() { mvn -q -pl "$1" spring-boot:run > "logs/$1.log" 2>&1 & echo "started $1"; }
run discovery-service; sleep 25
run auth-service; sleep 25
run donor-service; run hospital-service; run audit-service; sleep 20
run request-service; sleep 15
run api-gateway
echo "Eureka dashboard: http://localhost:8761   API: http://localhost:8081"
