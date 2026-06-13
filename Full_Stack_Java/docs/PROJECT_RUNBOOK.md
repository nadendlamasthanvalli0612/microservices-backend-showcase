# Project Runbook

## A. Project Analysis Summary

This repository is a Java 17, Spring Boot microservices project for a job portal / recruitment workflow.

Build system:

- Root project: Maven aggregator POM at `pom.xml`.
- Active reactor modules: `proj3-common-module`, `admin-server`, `eureka-server`, `auth-service`, `job-service`, `candidate-service`, `recruiter-service`, `search-service-elastic`, `notification-service`, `application-service`.
- Inactive/alternate module: `search-service` is present but commented out in the root POM. It uses Cassandra instead of Elasticsearch.
- Maven command on this machine: use the module Maven Wrapper because global `mvn` is not installed.
- Java target: 17.
- Spring Boot: most modules use `2.7.4`; `auth-service` uses `2.7.3`.
- Spring Cloud BOM: `2021.0.4`.

Verified build status:

- Active reactor build: passed with `clean install -DskipTests`.
- React ops dashboard build: passed with `npm run build` in `ops-dashboard-ui`.
- Inactive Cassandra `search-service`: passed standalone with `clean package -DskipTests`.
- Full tests: `auth-service` context test fails when MySQL is not running because it starts JPA/Hibernate and executes DDL.

## B. Microservices List

| Module | Port | Purpose | Main datastore/dependencies |
| --- | ---: | --- | --- |
| `proj3-common-module` | n/a | Shared DTOs, JWT parsing/filtering, common response/error classes | Shared library |
| `admin-server` | 9090 | Spring Boot Admin UI for service health, logs, metrics, environment, and actuator endpoints | Actuator, Eureka client, Prometheus metrics |
| `eureka-server` | 8761 | Service discovery dashboard and registry | Spring Cloud Netflix Eureka |
| `auth-service` | 8070 | User registration, login, JWT generation | MySQL `auth-db` |
| `candidate-service` | 8082 | Candidate profile CRUD and candidate-created events | MongoDB `candidate-db`, Kafka |
| `job-service` | 8083 | Job CRUD, job-created events, application job validation listener | MongoDB `job-db`, Kafka |
| `recruiter-service` | 8084 | Recruiter and company management | MongoDB `recruiter-db`, Kafka producer config present |
| `application-service` | 8085 | Candidate job applications and async job existence checks | MongoDB `application-db`, Kafka |
| `search-service-elastic` | 8081 | Search API backed by Elasticsearch and Redis cache | Kafka, Elasticsearch, Redis |
| `notification-service` | 8087 | Email notification REST API and Kafka email consumer | Kafka, SMTP |
| `search-service` | 8081 | Alternate search service backed by Cassandra | Cassandra, Kafka, Redis; not active in root build |

Eureka Discovery Server is available as `eureka-server`. Spring Boot Admin is available as `admin-server`. No Config Server or API Gateway module exists in this repository.

## C. Dependency Setup

Required for the active stack:

- JDK 17 recommended. JDK 25 works after the Lombok compiler configuration changes, but Spring Boot 2.7 is safest on Java 17.
- Docker Desktop if using `docker-compose.yml`.
- MySQL 8 for `auth-service`.
- MongoDB for candidate, job, recruiter, and application services.
- Kafka and Zookeeper.
- Redis.
- Elasticsearch 8.3.x with security disabled for local development.
- SMTP credentials only if you want real email sending.
- Zipkin is optional; all services default to `ZIPKIN_ENABLED=false`.
- Spring Boot Admin runs on `9090`.
- Prometheus runs on host port `9091` and scrapes `/actuator/prometheus`.
- Grafana runs on host port `3001` with the default local login `admin` / `admin`.
- React ops dashboard runs from `ops-dashboard-ui` on `3000`.

Docker setup:

```powershell
cd E:\projects\codex_code\Full_Stack_Java
docker compose up -d mysql mongodb zookeeper kafka redis elasticsearch zipkin kafdrop eureka-server
docker compose up -d --build
```

React ops dashboard:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\ops-dashboard-ui
npm install
npm run dev
```

Local setup without Docker:

```sql
CREATE DATABASE IF NOT EXISTS `auth-db`;
```

```powershell
$env:MYSQL_URL="localhost"
$env:MYSQL_PORT="3306"
$env:MYSQL_DB_NAME="auth-db"
$env:MYSQL_USERNAME="root"
$env:MYSQL_PASSWORD="root"

$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
$env:REDIS_HOST="localhost"
$env:REDIS_PORT="6379"
$env:REDIS_PASSWORD="redis-pass"
$env:ELASTIC_HOST="localhost"
$env:ELASTIC_PORT="9200"
```

For local MongoDB without authentication, no Mongo env var is needed because each Mongo service now defaults to a local no-auth URI. For authenticated MongoDB, set service-specific `MONGO_URI`.

## D. MongoDB Compass Setup

Compass connection for local no-auth MongoDB:

```text
mongodb://localhost:27017
```

Compass connection for the Docker MongoDB in this repo:

```text
mongodb://mongo:mongo@localhost:27017/?authSource=admin
```

Create these databases and collections:

| Database | Collection | Java document |
| --- | --- | --- |
| `candidate-db` | `Candidate` | `candidate-service.entity.Candidate` |
| `job-db` | `Job` | `job-service.entity.Job` |
| `recruiter-db` | `Company` | `recruiter-service.domain.Company` |
| `recruiter-db` | `Recruiter` | `recruiter-service.domain.Recruiter` |
| `application-db` | `Application` | `application-service.model.Application` |

MongoDB creates collections automatically on first insert. Manual creation is optional.

Sample `candidate-db.Candidate` document:

```json
{
  "_id": "cand-001",
  "fullName": "Asha Rao",
  "email": "asha.rao@example.com",
  "summary": "Full stack Java developer with Spring Boot experience.",
  "skillDesc": "Java, Spring Boot, MongoDB, Kafka, React",
  "address": "Hyderabad, India"
}
```

Sample `job-db.Job` document:

```json
{
  "_id": "job-001",
  "title": "Java Full Stack Developer",
  "description": "Build Spring Boot microservices and React frontends.",
  "position": "Software Engineer",
  "category": "Engineering",
  "skills": ["Java", "Spring Boot", "MongoDB", "Kafka", "React"]
}
```

Sample `recruiter-db.Company` document:

```json
{
  "_id": "comp-001",
  "name": "acme technologies",
  "recruiters": []
}
```

Sample `recruiter-db.Recruiter` document:

```json
{
  "_id": "rec-001",
  "name": "Neha Sharma",
  "email": "neha.sharma@example.com",
  "phone": "+91-9000000000",
  "recruiterCompany": "Acme Technologies",
  "companies": [
    {
      "$ref": "Company",
      "$id": "comp-001"
    }
  ]
}
```

Sample `application-db.Application` document:

```json
{
  "_id": "app-001",
  "resumeVersion": 1.01,
  "candidateId": "cand-001",
  "jobId": "job-001",
  "date": {
    "$date": "2026-06-09T00:00:00.000Z"
  },
  "version": 0,
  "status": false
}
```

Important: `Application.resumeVersion` has a unique index. Use a different `resumeVersion` for each inserted application or remove that uniqueness in code if it is not a real business constraint.

## E. Build Commands

Because global Maven is not installed on this machine, use the Maven Wrapper.

PowerShell full active build:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\proj3-common-module
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
.\mvnw.cmd -f ..\pom.xml clean install -DskipTests
```

PowerShell with the installed JDK 25 on this machine:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\proj3-common-module
$env:JAVA_HOME="C:\Program Files\Java\jdk-25"
.\mvnw.cmd -f ..\pom.xml clean install -DskipTests
```

Windows CMD full active build:

```cmd
cd /d E:\projects\codex_code\Full_Stack_Java\proj3-common-module
set JAVA_HOME=C:\Program Files\Java\jdk-17
mvnw.cmd -f ..\pom.xml clean install -DskipTests
```

Standalone build order:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\proj3-common-module
.\mvnw.cmd clean install -DskipTests
.\mvnw.cmd -f ..\admin-server\pom.xml clean package -DskipTests
.\mvnw.cmd -f ..\eureka-server\pom.xml clean package -DskipTests

cd ..\auth-service
.\mvnw.cmd clean package -DskipTests

cd ..\job-service
.\mvnw.cmd clean package -DskipTests

cd ..\candidate-service
.\mvnw.cmd clean package -DskipTests

cd ..\recruiter-service
.\mvnw.cmd clean package -DskipTests

cd ..\search-service-elastic
.\mvnw.cmd clean package -DskipTests

cd ..\notification-service
.\mvnw.cmd clean package -DskipTests

cd ..\application-service
.\mvnw.cmd clean package -DskipTests
```

Inactive Cassandra search service:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\search-service
.\mvnw.cmd clean package -DskipTests
```

Use `-DskipTests` unless all external services needed by context tests are running.

## F. Run Order

With Docker:

1. Build jars with Maven.
2. Start infrastructure: MySQL, MongoDB, Zookeeper, Kafka, Redis, Elasticsearch.
3. Start `eureka-server`.
4. Start `admin-server`.
5. Start `auth-service`.
6. Start `search-service-elastic`.
7. Start `candidate-service`, `job-service`, `recruiter-service`.
8. Start `application-service`.
9. Start `notification-service`.
10. Start Prometheus and Grafana.
11. Start `ops-dashboard-ui`.

Without Docker:

1. MongoDB.
2. MySQL.
3. Zookeeper/Kafka.
4. Redis.
5. Elasticsearch.
6. Eureka Server.
7. Spring Boot Admin Server.
8. Services in the same order as above.
9. React ops dashboard.

## G. Service-wise Run Commands

PowerShell, local services:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\proj3-common-module
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
.\mvnw.cmd -f ..\eureka-server\pom.xml spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\admin-server
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
$env:EUREKA_CLIENT_SERVICEURL_DEFAULTZONE="http://localhost:8761/eureka/"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\auth-service
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\search-service-elastic
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
$env:REDIS_HOST="localhost"
$env:REDIS_PASSWORD="redis-pass"
$env:ELASTIC_HOST="localhost"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\candidate-service
$env:MONGO_URI="mongodb://localhost:27017/candidate-db"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\job-service
$env:MONGO_URI="mongodb://localhost:27017/job-db"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\recruiter-service
$env:MONGO_URI="mongodb://localhost:27017/recruiter-db"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\application-service
$env:MONGO_URI="mongodb://localhost:27017/application-db"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run
```

```powershell
cd E:\projects\codex_code\Full_Stack_Java\notification-service
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
$env:MAIL_USERNAME="your-gmail-address@gmail.com"
$env:MAIL_PASSWORD="your-gmail-app-password"
.\mvnw.cmd spring-boot:run
```

Health/status URLs:

| Service | URL |
| --- | --- |
| Eureka | `http://localhost:8761/` and `http://localhost:8761/actuator/health` |
| Spring Boot Admin | `http://localhost:9090/` and `http://localhost:9090/actuator/health` |
| React Ops Dashboard | `http://localhost:3000/` |
| Auth | `http://localhost:8070/` and `http://localhost:8070/actuator/health` |
| Search Elastic | `http://localhost:8081/` and `http://localhost:8081/actuator/health` |
| Candidate | `http://localhost:8082/` and `http://localhost:8082/actuator/health` |
| Job | `http://localhost:8083/` and `http://localhost:8083/actuator/health` |
| Recruiter | `http://localhost:8084/` and `http://localhost:8084/actuator/health` |
| Application | `http://localhost:8085/` and `http://localhost:8085/apply/status` |
| Notification | `http://localhost:8087/` and `http://localhost:8087/actuator/health` |
| Kafdrop | `http://localhost:9000/` |
| Elasticsearch | `http://localhost:9200/` |
| Prometheus | `http://localhost:9091/` |
| Grafana | `http://localhost:3001/` |
| Zipkin | `http://localhost:9411/` |

Swagger/OpenAPI URLs:

| Service | Swagger UI |
| --- | --- |
| Eureka | `http://localhost:8761/swagger-ui.html` |
| Auth | `http://localhost:8070/swagger-ui.html` |
| Search Elastic | `http://localhost:8081/swagger-ui.html` |
| Candidate | `http://localhost:8082/swagger-ui.html` |
| Job | `http://localhost:8083/swagger-ui.html` |
| Recruiter | `http://localhost:8084/swagger-ui.html` |
| Application | `http://localhost:8085/swagger-ui.html` |
| Notification | `http://localhost:8087/swagger-ui.html` |

## H. Required Config Changes

Already applied in this workspace:

- Replaced MongoDB username/password/host pieces with `spring.data.mongodb.uri` in `candidate-service`, `job-service`, `recruiter-service`, and `application-service`.
- Replaced incorrect/commented Docker `SPRING_DATASOURCE_URL` MongoDB hints with service-specific `MONGO_URI` in `docker-compose.yml`.
- Added full infrastructure services to root `docker-compose.yml`.
- Added Docker container environment variables for Kafka, MongoDB, MySQL, Redis, Elasticsearch, and Zipkin.
- Added Eureka Server, Eureka client registration, and Docker compose wiring for service discovery.
- Added explicit Swagger/OpenAPI paths and Swagger URL metadata for Eureka tracking.
- Removed hard-coded notification email credentials from `notification-service`.
- Added configurable `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_PORT`.
- Added `spring.application.name` to `notification-service`.
- Added MySQL Hibernate dialect to `auth-service`.
- Pinned Lombok `1.18.42` and added explicit `maven-compiler-plugin` annotation processor paths in all modules, needed for newer JDKs.
- Removed Lombok dependency from common JWT logger/constructor path by making that code explicit.
- Fixed `ApplicationService.update(...)` so updates are saved back to MongoDB without losing the existing document id/version.
- Split application job-check responses onto `application-response-events`, so `job-events` only carries `JobDTO` messages for search indexing.
- Corrected `search-service-elastic` cache keys to use actual entity properties.
- Disabled batch listener mode for active single-message Kafka consumers.
- Added Spring Boot Admin Server on `9090` and Admin client registration to Eureka and each active service.
- Expanded Actuator exposure for health, metrics, Prometheus, logs, env, mappings, beans, caches, and thread dumps.
- Added Prometheus and Grafana Docker services plus provisioning for a starter SWA microservices dashboard.
- Added JaVers auditing to `auth-service`, `candidate-service`, `job-service`, `recruiter-service`, and `application-service`.
- Added `ops-dashboard-ui`, a React/Vite operations dashboard that reads service health and metrics from Actuator endpoints.

Remaining notable issues:

- Full `mvn test` still requires MySQL for the `auth-service` Spring context test. Use `-DskipTests` for compile/package verification when MySQL is not running.

## I. API/Function Documentation

Auth service:

- `POST /auth/create-user`
  - Request: `{ "fullName": "Asha Rao", "email": "user@example.com", "password": "secret" }`
  - Creates a user in MySQL. The service currently assigns `ROLE_CANDIDATE` automatically.
- `POST /auth/login`
  - Request: `{ "username": "user@example.com", "password": "secret" }`
  - Returns a JWT token.

Candidate service:

- `POST /create-candidate-profile`
  - Saves a candidate in MongoDB.
  - Publishes `CandidateDTO` to `candidate-events`.
  - Publishes `EmailDto` to `notification-events`.
- `GET /{id}`
  - Fetches a candidate by Mongo `_id`.
- `GET /all`
  - Fetches all candidates.

Job service:

- `POST /create`
  - Saves a job in MongoDB.
  - Publishes `JobDTO` to `job-events`.
  - Publishes `EmailDto` to `notification-events`.
- `GET /{id}`
  - Fetches a job by Mongo `_id`.
- `GET /all`
  - Fetches all jobs.
- Kafka listener on `application-events`
  - Receives `JobRequest`.
  - Checks whether job exists.
  - Publishes an `ApplicationResponse` to `application-response-events`.

Recruiter service:

- `POST /create-recruiter`
  - Creates companies if missing.
  - Saves recruiter and DBRef company links.
- `GET /all`
  - Lists recruiters.
- `GET /companies`
  - Lists companies linked to recruiters.

Application service:

- `GET /apply/status`
  - Simple status check.
- `POST /apply`
  - Saves an application if candidate/job pair is new.
  - Publishes `JobRequest` to `application-events`.
- `GET /apply`
  - Lists applications.
- `GET /apply/{id}`
  - Fetches application by id.
- `PUT /apply`
  - Persists an existing application update by id.
- Kafka listener on `application-response-events`
  - Receives `ApplicationResponse`.
  - Updates application status when job exists.

Search service elastic:

- `GET /job/all?title=Java`
  - Searches `job_index`.
- `GET /job/{jobId}`
  - Gets one job document from `job_index`.
- `GET /candidate/all?fullName=Asha`
  - Searches `candidate_index`.
- `GET /candidate/{candidateId}`
  - Gets one candidate document from `candidate_index`.
- `GET /test/job/save`
  - Inserts a test job into Elasticsearch.
- `GET /test/candidate/save`
  - Inserts a test candidate into Elasticsearch.
- Kafka listeners:
  - `job-events` -> maps `JobDTO` into `job_index`.
  - `candidate-events` -> maps `CandidateDTO` into `candidate_index`.

Notification service:

- `POST /notification/candidate/send-email`
  - Sends an email from REST request body.
- `POST /notification/recruiter/send-email`
  - Sends an email from REST request body.
- Kafka listener:
  - `notification-events` -> sends email from `EmailDto`.

## J. Troubleshooting Guide

Maven not found:

```powershell
cd E:\projects\codex_code\Full_Stack_Java\proj3-common-module
.\mvnw.cmd -f ..\pom.xml clean install -DskipTests
```

`JAVA_HOME not found`:

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
```

Lombok getters/loggers not generated:

- Fixed by pinning Lombok `1.18.42` and adding explicit annotation processor paths.
- This matters on newer JDKs where annotation processors are not auto-discovered.

Tests fail in `auth-service`:

- Start MySQL first, or keep using `-DskipTests`.
- The failing test is a full Spring context test that needs JDBC access for DDL.

Docker daemon not running:

- Start Docker Desktop, then run `docker compose up -d`.

Port conflicts found on this machine:

- `27017` is already used by `mongod`.
- `6379` is already used by `redis-server`.
- `8081` is already used by `TNSLSNR`; change search-service `SERVER_PORT` or stop the conflicting process.

Find port owner:

```powershell
Get-NetTCPConnection -State Listen | Where-Object { $_.LocalPort -eq 8081 }
Get-Process -Id <OwningProcessId>
```

Mongo connection error:

- Local no-auth: use `MONGO_URI=mongodb://localhost:27017/<database>`.
- Docker auth: use `mongodb://mongo:mongo@mongodb:27017/<database>?authSource=admin`.
- Compass Docker URI: `mongodb://mongo:mongo@localhost:27017/?authSource=admin`.

Kafka connection error:

- From host/local services: `KAFKA_BOOTSTRAP_SERVERS=localhost:9092`.
- From Docker containers: `KAFKA_BOOTSTRAP_SERVERS=kafka:29092`.
- Kafdrop URL: `http://localhost:9000/`.

Redis connection error:

- Host: `localhost:6379`, password `redis-pass`.
- Docker service: `redis:6379`, password `redis-pass`.

Elasticsearch connection error:

- Start Elasticsearch with security disabled for this project.
- Check `http://localhost:9200/`.
- Docker service name is `elasticsearch`.

Email errors:

- Set `MAIL_USERNAME` and `MAIL_PASSWORD`.
- For Gmail, use an app password, not the normal account password.
- Leaving mail env vars blank lets the service start, but actual email sends will fail.

## K. Final Checklist to Confirm All Services Are Running

1. `docker compose config --quiet` passes.
2. `docker compose ps` shows infrastructure containers running.
3. `http://localhost:8761/` opens Eureka and lists registered services.
4. `http://localhost:8070/` returns `Working`.
5. `http://localhost:8081/` returns `Working`.
6. `http://localhost:8082/` returns `Working`.
7. `http://localhost:8083/` returns `Working`.
8. `http://localhost:8084/` returns `Working`.
9. `http://localhost:8085/` returns `Working`.
10. `http://localhost:8087/` returns `Working`.
11. `http://localhost:9000/` opens Kafdrop.
12. `http://localhost:9200/` returns Elasticsearch cluster JSON.
13. Swagger UI opens on each service at `/swagger-ui.html`.
14. Compass can connect to MongoDB and see `candidate-db`, `job-db`, `recruiter-db`, and `application-db`.
15. Create a user with `auth-service`, log in, and use the JWT as `Authorization: Bearer <token>` for secured business APIs.
