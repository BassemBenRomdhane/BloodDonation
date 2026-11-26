@echo off
REM Starts every service in its own window. Run "mvn clean install -DskipTests" once before.
REM Order matters: discovery first, then auth (seeds the demo accounts), then the others, gateway last.
start "discovery-service" cmd /k mvn -q -pl discovery-service spring-boot:run
timeout /t 25 /nobreak > nul
start "auth-service" cmd /k mvn -q -pl auth-service spring-boot:run
timeout /t 25 /nobreak > nul
start "donor-service" cmd /k mvn -q -pl donor-service spring-boot:run
start "hospital-service" cmd /k mvn -q -pl hospital-service spring-boot:run
start "audit-service" cmd /k mvn -q -pl audit-service spring-boot:run
timeout /t 20 /nobreak > nul
start "request-service" cmd /k mvn -q -pl request-service spring-boot:run
timeout /t 15 /nobreak > nul
start "api-gateway" cmd /k mvn -q -pl api-gateway spring-boot:run
