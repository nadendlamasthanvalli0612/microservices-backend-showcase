# Technical Documentation and Developer User Manual

Project: Full Stack Java Microservices Recruitment Platform  
Generated: 2026-06-13  
Audience: developers, DevOps engineers, QA engineers, support engineers, and handover teams

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Technology Stack](#2-technology-stack)
3. [System Architecture](#3-system-architecture)
4. [Environment Setup](#4-environment-setup)
5. [Build and Deployment Guide](#5-build-and-deployment-guide)
6. [Configuration Management](#6-configuration-management)
7. [Service Documentation](#7-service-documentation)
8. [Database Documentation](#8-database-documentation)
9. [Security Implementation](#9-security-implementation)
10. [Messaging and Integration](#10-messaging-and-integration)
11. [API Documentation](#11-api-documentation)
12. [Commands Reference](#12-commands-reference)
13. [Troubleshooting Guide](#13-troubleshooting-guide)
14. [Monitoring and Maintenance](#14-monitoring-and-maintenance)
15. [Developer User Manual](#15-developer-user-manual)
16. [Testing Documentation](#16-testing-documentation)
17. [Operational Flow](#17-operational-flow)
18. [Known Gaps and Handover Notes](#18-known-gaps-and-handover-notes)

## 1. Project Overview

### Purpose

This repository implements a microservices-based recruitment/job application platform. It supports user registration and login, candidate profile creation, job posting, recruiter/company management, job application submission, asynchronous search indexing, email notification, and operational monitoring.

The system is designed as a collection of independently deployable Spring Boot services coordinated through Eureka service discovery, Kafka messaging, database-per-service persistence, and observability tooling.

### Business Requirements

The source code currently supports these business capabilities:

| Capability | Description | Owning service |
| --- | --- | --- |
| User registration and login | Register users and generate JWT access tokens | `auth-service` |
| Candidate profile management | Create and retrieve candidate profiles | `candidate-service` |
| Job management | Create and retrieve job postings | `job-service` |
| Recruiter and company management | Create recruiters, manage company references, list companies | `recruiter-service` |
| Job application flow | Apply candidate profiles to jobs and track application records | `application-service` |
| Search | Index candidate and job events into Elasticsearch and query them | `search-service-elastic` |
| Notification | Send emails directly by REST or asynchronously through Kafka events | `notification-service` |
| Discovery and administration | Register services, view service health, inspect metrics/logs | `eureka-server`, `admin-server`, Prometheus, Grafana |
| Operations dashboard | React/Vite dashboard for viewing local service and monitoring links | `ops-dashboard-ui` |

### High-Level Architecture

```mermaid
flowchart LR
    Client[API Clients / Postman / React UI] --> Auth[auth-service]
    Client --> Candidate[candidate-service]
    Client --> Job[job-service]
    Client --> Recruiter[recruiter-service]
    Client --> Application[application-service]
    Client --> Search[search-service-elastic]
    Client --> Notification[notification-service]

    Auth --> MySQL[(MySQL auth-db)]
    Candidate --> MongoCandidate[(MongoDB candidate-db)]
    Job --> MongoJob[(MongoDB job-db)]
    Recruiter --> MongoRecruiter[(MongoDB recruiter-db)]
    Application --> MongoApplication[(MongoDB application-db)]

    Candidate --> Kafka[(Kafka)]
    Job --> Kafka
    Application --> Kafka
    Kafka --> Search
    Kafka --> Notification
    Search --> Elasticsearch[(Elasticsearch)]
    Search --> Redis[(Redis cache)]

    Auth --> Eureka[Eureka Server]
    Candidate --> Eureka
    Job --> Eureka
    Recruiter --> Eureka
    Application --> Eureka
    Search --> Eureka
    Notification --> Eureka
    Admin[Spring Boot Admin] --> Eureka

    Prometheus[Prometheus] --> Actuator[Actuator endpoints]
    Grafana[Grafana] --> Prometheus
    Zipkin[Zipkin] -. optional traces .-> Auth
```

### Repository Modules

The root Maven aggregator is `pom.xml`. Active modules:

| Module | Purpose |
| --- | --- |
| `proj3-common-module` | Shared DTOs, JWT parsing, JWT filter, shared security user details |
| `eureka-server` | Netflix Eureka service registry |
| `admin-server` | Spring Boot Admin server |
| `auth-service` | User persistence, login, JWT token creation |
| `candidate-service` | Candidate profile REST API and profile-created events |
| `job-service` | Job REST API, job-created events, application job validation |
| `recruiter-service` | Recruiter and company REST API |
| `application-service` | Job application REST API and Kafka validation workflow |
| `search-service-elastic` | Active Elasticsearch-backed search service |
| `notification-service` | Email REST API and Kafka email consumer |
| `ops-dashboard-ui` | React/Vite local operations dashboard |

Inactive/legacy module:

| Module | Status |
| --- | --- |
| `search-service` | Cassandra-backed search implementation. It exists in the repository but is commented out in the root Maven module list. |

## 2. Technology Stack

### Languages and Runtime

| Area | Technology |
| --- | --- |
| Backend language | Java 17 target |
| Backend framework | Spring Boot 2.7.x |
| Frontend language | JavaScript, JSX |
| Frontend framework | React 18, Vite 5 |
| Build tool | Maven, Maven Wrapper in modules |
| Container runtime | Docker, Docker Compose |
| Optional orchestration | Kubernetes, Minikube manifests |

### Backend Libraries and Frameworks

| Category | Libraries |
| --- | --- |
| REST APIs | Spring MVC, Spring Boot Starter Web |
| Security | Spring Security, JWT via `io.jsonwebtoken:jjwt` |
| Persistence | Spring Data JPA, Spring Data MongoDB |
| Messaging | Spring Kafka |
| Discovery | Spring Cloud Netflix Eureka |
| Admin dashboard | Spring Boot Admin 2.7.16 |
| API documentation | Springdoc OpenAPI UI 1.7.0 |
| Observability | Spring Boot Actuator, Micrometer Prometheus, Spring Cloud Sleuth, Zipkin |
| Audit | JaVers SQL and Mongo starters |
| Caching | Spring Data Redis, Redis cache manager |
| Search | Elasticsearch Java API client |
| Mail | Spring Boot Starter Mail |
| Tests | Spring Boot Test, JUnit 4, JUnit 5, Mockito, Spring Kafka Test |
| Utility | Lombok |

### Data Stores

| Store | Usage |
| --- | --- |
| MySQL 8 | Auth user and role data |
| MongoDB 6 | Candidate, job, recruiter, company, application data |
| Elasticsearch 8.3.2 | Search indices for jobs and candidates |
| Redis 7 | Search service cache |
| Kafka 7.4.0 | Domain events and asynchronous integration |

### Third-Party and Infrastructure Integrations

| Integration | Purpose |
| --- | --- |
| Gmail SMTP | Email sending in `notification-service` |
| Prometheus | Scrape Actuator metrics |
| Grafana | Dashboards over Prometheus |
| Zipkin | Distributed tracing target when enabled |
| Kafdrop | Kafka topic/browser UI |
| Postman | API collection and local environment |
| Docker Desktop | Local container runtime |
| Kubernetes/Minikube | Optional deployment target |

## 3. System Architecture

### Microservices Overview

| Service | Port | Persistence | Main dependencies | Events |
| --- | ---: | --- | --- | --- |
| `eureka-server` | 8761 | None | Spring Cloud Eureka | None |
| `admin-server` | 9090 | None | Eureka, Actuator clients | None |
| `auth-service` | 8070 | MySQL | Spring Security, JWT, JaVers SQL | None |
| `candidate-service` | 8082 | MongoDB | Kafka, JWT filter, JaVers Mongo | Produces `candidate-events`, `notification-events` |
| `job-service` | 8083 | MongoDB | Kafka, JWT filter, JaVers Mongo | Produces `job-events`, `notification-events`, consumes `application-events` |
| `recruiter-service` | 8084 | MongoDB | JWT filter, JaVers Mongo | None currently |
| `application-service` | 8085 | MongoDB | Kafka, JWT filter, JaVers Mongo | Produces `application-events`, consumes `application-response-events` |
| `search-service-elastic` | 8081 container, 8088 local host in compose | Elasticsearch, Redis | Kafka, JWT filter | Consumes `candidate-events`, `job-events` |
| `notification-service` | 8087 | None | Kafka, SMTP | Consumes `notification-events` |
| `ops-dashboard-ui` | 3000 | None | React, Vite | Browser only |

### Service Communication Flow

Communication is split between synchronous REST and asynchronous Kafka.

Synchronous REST:

| Caller | Target | Purpose |
| --- | --- | --- |
| Client/Postman/React | `auth-service` | Register/login and obtain JWT |
| Client/Postman/React | Domain services | Candidate, job, recruiter, application, search, notification APIs |
| Prometheus | All Actuator-enabled services | Metrics scraping |
| Spring Boot Admin | All registered services | Health, metadata, logs, metrics |

Asynchronous Kafka:

| Topic | Producer | Consumer | Payload |
| --- | --- | --- | --- |
| `candidate-events` | `candidate-service` | `search-service-elastic` | `CandidateDTO` |
| `job-events` | `job-service` | `search-service-elastic` | `JobDTO` |
| `notification-events` | `candidate-service`, `job-service` | `notification-service` | `EmailDto` |
| `application-events` | `application-service` | `job-service` | `JobRequest` |
| `application-response-events` | `job-service` | `application-service` | `ApplicationResponse` |

### API Gateway Configuration

There is no dedicated API Gateway service in the active Maven modules. External clients currently call service ports directly:

| Service | Typical local URL |
| --- | --- |
| Auth | `http://localhost:8070` |
| Candidate | `http://localhost:8082` |
| Job | `http://localhost:8083` |
| Recruiter | `http://localhost:8084` |
| Application | `http://localhost:8085` |
| Search | `http://localhost:8088` in Docker Compose/local host mapping |
| Notification | `http://localhost:8087` |

Kubernetes ingress manifests exist under `k8s/`, but they do not replace a code-level Spring Cloud Gateway module. If a single external API hostname is required, use Kubernetes ingress or add a Spring Cloud Gateway service with route definitions for each microservice.

### Service Dependencies

```mermaid
flowchart TD
    Eureka --> Admin
    Eureka --> Auth
    Eureka --> Candidate
    Eureka --> Job
    Eureka --> Recruiter
    Eureka --> Application
    Eureka --> Search
    Eureka --> Notification

    MySQL --> Auth
    MongoDB --> Candidate
    MongoDB --> Job
    MongoDB --> Recruiter
    MongoDB --> Application
    Kafka --> Candidate
    Kafka --> Job
    Kafka --> Application
    Kafka --> Search
    Kafka --> Notification
    Elasticsearch --> Search
    Redis --> Search
    SMTP[Gmail SMTP] --> Notification
    Prometheus --> Grafana
```

### Database Relationships

The application primarily follows database-per-service ownership.

| Service | Database | Main relationship |
| --- | --- | --- |
| `auth-service` | MySQL `auth-db` | `users` to `users_roles` through JPA element collection |
| `candidate-service` | MongoDB `candidate-db` | Candidate documents are independent |
| `job-service` | MongoDB `job-db` | Job documents are independent |
| `recruiter-service` | MongoDB `recruiter-db` | Recruiter documents reference Company documents with Mongo `@DBRef` |
| `application-service` | MongoDB `application-db` | Application documents store `candidateId` and `jobId` references by value |
| `search-service-elastic` | Elasticsearch | Search documents are projections of Kafka events |

## 4. Environment Setup

### Prerequisites

Install:

| Tool | Recommended version | Notes |
| --- | --- | --- |
| JDK | 17 | Maven modules target Java 17. JDK 25 has also been verified locally in this workspace. |
| Maven | 3.8+ | Maven Wrapper exists in modules. Root Maven can use installed `mvn`. |
| Docker Desktop | Recent stable | Required for Docker Compose stack and local infra. |
| Docker Compose | V2 | Invoked as `docker compose`. |
| Node.js | 18+ or 20+ | Required for `ops-dashboard-ui`. |
| npm | Bundled with Node | Required for React app install/build/dev. |
| Git | 2.40+ | Source control and CI operations. |
| Postman | Current desktop app | Optional API testing with included collection. |
| kubectl | Current stable | Optional Kubernetes deployment. |
| Minikube | Current stable | Optional local Kubernetes deployment. |

### Required Local Ports

| Component | Host port |
| --- | ---: |
| Eureka | 8761 |
| Spring Boot Admin | 9090 |
| Auth service | 8070 |
| Candidate service | 8082 |
| Job service | 8083 |
| Recruiter service | 8084 |
| Application service | 8085 |
| Search service | 8088 host mapping, 8081 inside service |
| Notification service | 8087 |
| MySQL | 3306 |
| MongoDB | 27018 host mapping, 27017 inside container |
| Kafka | 9092 |
| Zookeeper | 2181 |
| Kafdrop | 9000 |
| Redis | 6380 host mapping, 6379 inside container |
| Elasticsearch | 9200 |
| Zipkin | 9411 |
| Prometheus | 9091 |
| Grafana | 3001 |
| React operations dashboard | 3000 |

### Database Setup

The easiest local setup is Docker Compose:

```powershell
docker compose up -d mysql mongodb zookeeper kafka redis elasticsearch
```

MySQL defaults:

| Setting | Value |
| --- | --- |
| Host | `localhost` |
| Port | `3306` |
| Database | `auth-db` |
| Root username | `root` |
| Root password | `root` |

Mongo defaults:

| Setting | Value |
| --- | --- |
| Host | `localhost` |
| Port | `27018` |
| Username | `mongo` |
| Password | `mongo` |
| Auth DB | `admin` |

Redis defaults:

| Setting | Value |
| --- | --- |
| Host | `localhost` |
| Port | `6380` |
| Password | `redis-pass` |

Elasticsearch defaults:

| Setting | Value |
| --- | --- |
| URL | `http://localhost:9200` |
| Security | Disabled in Docker Compose |

## 5. Build and Deployment Guide

### Maven Build

From the repository root:

```powershell
mvn clean install -DskipTests
```

Run tests:

```powershell
mvn test
```

On Windows, if using an explicit JDK:

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
mvn clean install
```

If using the module wrapper from a module directory:

```powershell
cd proj3-common-module
.\mvnw.cmd -f ..\pom.xml clean install -DskipTests
```

### React Build

```powershell
cd ops-dashboard-ui
npm install
npm run build
```

Start the React operations dashboard:

```powershell
cd ops-dashboard-ui
npm run dev
```

Local URL:

```text
http://localhost:3000
```

### Docker Build and Run

Build all service images through Docker Compose:

```powershell
docker compose build
```

Start the full Docker Compose stack:

```powershell
docker compose up -d --build
```

Check container status:

```powershell
docker compose ps
```

View logs:

```powershell
docker compose logs -f auth-service
docker compose logs -f candidate-service
docker compose logs -f search-service-elastic
```

Stop stack:

```powershell
docker compose down
```

The service Dockerfiles use Eclipse Temurin 17 JRE images and run a packaged Spring Boot jar:

```dockerfile
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Local Script Startup

PowerShell scripts are available:

```powershell
.\scripts\start-local-services.ps1
.\scripts\stop-local-services.ps1
```

The start script launches the Java services locally and writes process IDs to `logs/local-services.pids`.

### Kubernetes Deployment

Kubernetes manifests exist under `k8s/`. The repository also includes `k8s/README.md` and `k8s/DEPLOYMENT.md`.

Basic Minikube flow:

```powershell
minikube start
kubectl create -f k8s/cores
kubectl create -f k8s/services
kubectl get pods
kubectl get svc
```

If using Minikube-local Docker images:

```powershell
minikube docker-env | Invoke-Expression
docker build -t candidate-service:latest .\candidate-service
```

Useful Kubernetes commands:

```powershell
kubectl logs deployment/candidate-service
kubectl describe pod <pod-name>
kubectl scale deployment candidate-service --replicas=2
kubectl delete -f k8s/services
kubectl delete -f k8s/cores
```

### CI/CD Process

Current GitHub Actions workflow:

| File | Behavior |
| --- | --- |
| `.github/workflows/maven.yml` | Runs on push and pull request to `develop`; sets up Temurin JDK 17; runs `mvn clean install -DskipTests`. |

Important CI note: the workflow file currently contains a stray line `=======`, which may make the YAML invalid. It also skips tests. Recommended pipeline:

1. Checkout source.
2. Set up JDK 17.
3. Cache Maven dependencies.
4. Run `mvn test`.
5. Run `mvn clean package`.
6. Set up Node and run `npm ci && npm run build` in `ops-dashboard-ui`.
7. Build Docker images.
8. Run `docker compose config --quiet`.
9. Push images to a registry.
10. Deploy to Kubernetes using `kubectl apply` or Helm.
11. Run smoke tests against `/actuator/health` and selected API endpoints.

## 6. Configuration Management

### Configuration Files

Each backend module owns its configuration under:

```text
<module>/src/main/resources/application.yml
```

Test configurations live under:

```text
<module>/src/test/resources/application.yml
```

The auth service also has:

```text
auth-service/src/main/resources/application-local.yml
```

### Common Environment Variables

| Variable | Purpose | Default or common value |
| --- | --- | --- |
| `APPLICATION_NAME` | Spring application name override | Service-specific default |
| `SERVER_PORT` | Service port override | Service-specific default |
| `SPRING_BOOT_ADMIN_CLIENT_URL` | Admin server URL | `http://localhost:9090` |
| `SPRING_BOOT_ADMIN_CLIENT_INSTANCE_SERVICE_URL` | Admin service URL metadata | `http://localhost:${server.port}` |
| `SPRING_BOOT_ADMIN_CLIENT_INSTANCE_MANAGEMENT_URL` | Admin management URL metadata | `http://localhost:${server.port}/actuator` |
| `SPRING_BOOT_ADMIN_CLIENT_INSTANCE_HEALTH_URL` | Admin health URL metadata | `http://localhost:${server.port}/actuator/health` |
| `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` | Eureka registry URL | `http://localhost:8761/eureka/` |
| `JWT_SECRET_KEY` | Shared JWT signing/validation key | `swa-proj1-jwt-secret` in development |
| `LOG_FILE` | External log file path | `logs/<service>.log` |
| `ZIPKIN_ENABLED` | Enable tracing export | `false` |
| `ZIPKIN_URL` | Zipkin endpoint | `http://localhost:9411` |

### Database Variables

Auth service:

| Variable | Purpose | Default |
| --- | --- | --- |
| `MYSQL_URL` | MySQL host | `localhost` |
| `MYSQL_PORT` | MySQL port | `3306` |
| `MYSQL_DB_NAME` | Database name | `auth-db` |
| `MYSQL_USERNAME` | DB username | `root` |
| `MYSQL_PASSWORD` | DB password | `root` |

Mongo-backed services:

| Variable | Purpose | Example |
| --- | --- | --- |
| `MONGO_URI` | Full MongoDB URI | `mongodb://mongo:mongo@localhost:27018/candidate-db?authSource=admin` |

Search service:

| Variable | Purpose | Default |
| --- | --- | --- |
| `ELASTIC_HOST` | Elasticsearch host | `localhost` |
| `ELASTIC_PORT` | Elasticsearch port | `9200` |
| `ELASTIC_USERNAME` | Optional username | Empty |
| `ELASTIC_PASSWORD` | Optional password | Empty |
| `REDIS_HOST` | Redis host | `localhost` |
| `REDIS_PORT` | Redis port | `6380` |
| `REDIS_PASSWORD` | Redis password | `redis-pass` |

Notification service:

| Variable | Purpose |
| --- | --- |
| `MAIL_USERNAME` | SMTP username/from address |
| `MAIL_PASSWORD` | SMTP password/app password |
| `MAIL_PORT` | SMTP port, default `465` |
| `SUPPORT_TEST_EMAIL` | Optional test/support email |

### Kafka Variables

| Variable | Purpose | Default |
| --- | --- | --- |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka bootstrap servers | `localhost:9092` |
| `KAFKA_CONSUMER_GROUP_ID` | Consumer group | `services-group` |
| `KAFKA_ENABLE_LISTENERS` | Enable/disable Kafka listeners | `true` |
| `KAFKA_CANDIDATE_TOPIC` | Candidate event topic | `candidate-events` |
| `KAFKA_JOB_TOPIC` | Job event topic | `job-events` |
| `KAFKA_APPLICATION_TOPIC` | Application request topic | `application-events` |
| `KAFKA_APPLICATION_RESPONSE_TOPIC` | Application response topic | `application-response-events` |
| `KAFKA_NOTIFICATION_TOPIC` | Email notification topic | `notification-events` |

### Secret Management

Current development defaults are stored in Compose files and application YAML through environment-variable defaults. For production:

1. Remove hardcoded default secrets from deploy manifests.
2. Store database passwords, Redis password, SMTP credentials, and JWT signing key in Kubernetes Secrets or a managed secret store.
3. Use unique `JWT_SECRET_KEY` per environment.
4. Rotate SMTP and database credentials periodically.
5. Disable public exposure of Actuator sensitive endpoints unless behind authentication.

## 7. Service Documentation

### Source Reference Map

| Area | Primary source references |
| --- | --- |
| Shared DTOs and JWT filter | `proj3-common-module/src/main/java/com/swa/proj3commonmodule/dto`, `proj3-common-module/src/main/java/com/swa/proj3commonmodule/security` |
| Eureka server | `eureka-server/src/main/java`, `eureka-server/src/main/resources/application.yml` |
| Admin server | `admin-server/src/main/java`, `admin-server/src/main/resources/application.yml` |
| Auth API and JWT creation | `auth-service/src/main/java/com/example/authservice/controller/AuthenticationController.java`, `auth-service/src/main/java/com/example/authservice/service/auth/AuthenticationServiceImpl.java`, `auth-service/src/main/java/com/example/authservice/security/JwtTokenProvider.java`, `auth-service/src/main/java/com/example/authservice/config/WebSecurityConfig.java` |
| Candidate API | `candidate-service/src/main/java/com/swa/candidateservice/controller/CandidateController.java`, `candidate-service/src/main/java/com/swa/candidateservice/service/CandidateServiceImpl.java`, `candidate-service/src/main/java/com/swa/candidateservice/entity/Candidate.java` |
| Job API and application validation listener | `job-service/src/main/java/com/swa/jobservice/controller/JobController.java`, `job-service/src/main/java/com/swa/jobservice/service/JobServiceImpl.java`, `job-service/src/main/java/com/swa/jobservice/config/JobListener.java`, `job-service/src/main/java/com/swa/jobservice/entity/Job.java` |
| Recruiter API | `recruiter-service/src/main/java/com/swa/recruiterservice/controller/RecruiterController.java`, `recruiter-service/src/main/java/com/swa/recruiterservice/service/RecruiterServiceImpl.java`, `recruiter-service/src/main/java/com/swa/recruiterservice/domain/Recruiter.java`, `recruiter-service/src/main/java/com/swa/recruiterservice/domain/Company.java` |
| Application API and response listener | `application-service/src/main/java/com/swa/application/controller/ApplicationController.java`, `application-service/src/main/java/com/swa/application/service/impl/ApplicationServiceImpl.java`, `application-service/src/main/java/com/swa/application/config/ApplicationListener.java`, `application-service/src/main/java/com/swa/application/model/Application.java` |
| Search API and indexing | `search-service-elastic/src/main/java/com/example/searchserviceelastic/controller/SearchController.java`, `search-service-elastic/src/main/java/com/example/searchserviceelastic/service/KafkaConsumerService.java`, `search-service-elastic/src/main/java/com/example/searchserviceelastic/service/impl/JobServiceImpl.java`, `search-service-elastic/src/main/java/com/example/searchserviceelastic/service/impl/CandidateServiceImpl.java`, `search-service-elastic/src/main/java/com/example/searchserviceelastic/config/ElasticConfig.java`, `search-service-elastic/src/main/java/com/example/searchserviceelastic/config/RedisConfig.java` |
| Notification API and Kafka consumer | `notification-service/src/main/java/com/swa/notificationservice/controller/NotificationController.java`, `notification-service/src/main/java/com/swa/notificationservice/service/EmailSenderService.java`, `notification-service/src/main/java/com/swa/notificationservice/consumer/NotificationConsumerService.java` |
| Docker Compose operations | `docker-compose.yml` |
| Kubernetes operations | `k8s/README.md`, `k8s/DEPLOYMENT.md`, `k8s/cores`, `k8s/services` |
| Monitoring | `monitoring/prometheus/prometheus.yml`, `monitoring/grafana/provisioning`, `monitoring/grafana/dashboards/swa-overview.json` |
| Postman tests | `postman/SWA_Microservices.postman_collection.json`, `postman/SWA_Local.postman_environment.json` |
| React operations UI | `ops-dashboard-ui/package.json`, `ops-dashboard-ui/src` |

### Eureka Server

| Item | Detail |
| --- | --- |
| Module | `eureka-server` |
| Main class | `EurekaServerApplication` |
| Port | 8761 |
| Purpose | Service registry for Spring Cloud clients |
| Key annotation | `@EnableEurekaServer` |
| UI | `http://localhost:8761` |

### Admin Server

| Item | Detail |
| --- | --- |
| Module | `admin-server` |
| Main class | `AdminServerApplication` |
| Port | 9090 |
| Purpose | Spring Boot Admin monitoring dashboard |
| Key annotation | `@EnableAdminServer` |
| UI | `http://localhost:9090` |

### Auth Service

| Item | Detail |
| --- | --- |
| Module | `auth-service` |
| Port | 8070 |
| Persistence | MySQL |
| Key source files | `AuthenticationController`, `AuthenticationServiceImpl`, `JwtTokenProvider`, `WebSecurityConfig`, `User` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/auth/create-user` | Register user with default role `ROLE_CANDIDATE` |
| `POST` | `/auth/login` | Authenticate and return JWT |

Create user example:

```json
{
  "email": "candidate@example.com",
  "password": "Password123"
}
```

Login response example:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

### Candidate Service

| Item | Detail |
| --- | --- |
| Module | `candidate-service` |
| Port | 8082 |
| Persistence | MongoDB `candidate-db` |
| Events produced | `candidate-events`, `notification-events` |
| Key source files | `CandidateController`, `CandidateServiceImpl`, `Candidate`, `CandidateRepository` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/create-candidate-profile` | Create candidate profile |
| `GET` | `/{id}` | Get candidate by id |
| `GET` | `/all` | List all candidates |

Create candidate example:

```json
{
  "fullName": "Jane Candidate",
  "email": "jane@example.com",
  "summary": "Java backend engineer",
  "skillDesc": "Java, Spring Boot, Kafka",
  "address": "Chicago, IL"
}
```

### Job Service

| Item | Detail |
| --- | --- |
| Module | `job-service` |
| Port | 8083 |
| Persistence | MongoDB `job-db` |
| Events produced | `job-events`, `notification-events`, `application-response-events` |
| Events consumed | `application-events` |
| Key source files | `JobController`, `JobServiceImpl`, `JobListener`, `Job`, `JobRepository` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/create` | Create job |
| `GET` | `/{id}` | Get job by id |
| `GET` | `/all` | List all jobs |

Create job example:

```json
{
  "title": "Senior Java Developer",
  "description": "Build Spring Boot microservices",
  "position": "Backend Engineer",
  "category": "Engineering",
  "skills": ["Java", "Spring Boot", "Kafka"]
}
```

### Recruiter Service

| Item | Detail |
| --- | --- |
| Module | `recruiter-service` |
| Port | 8084 |
| Persistence | MongoDB `recruiter-db` |
| Key source files | `RecruiterController`, `RecruiterServiceImpl`, `Recruiter`, `Company` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/create-recruiter` | Create recruiter and link companies |
| `GET` | `/all` | List recruiters |
| `GET` | `/companies` | List companies |

Create recruiter example:

```json
{
  "name": "Alex Recruiter",
  "email": "alex@example.com",
  "phone": "555-0101",
  "recruiterCompany": "Acme Talent",
  "companies": [
    { "name": "acme" },
    { "name": "globex" }
  ]
}
```

### Application Service

| Item | Detail |
| --- | --- |
| Module | `application-service` |
| Port | 8085 |
| Persistence | MongoDB `application-db` |
| Events produced | `application-events` |
| Events consumed | `application-response-events` |
| Key source files | `ApplicationController`, `ApplicationServiceImpl`, `ApplicationListener`, `Application`, `ApplicationRepository` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/apply/status` | Basic running status |
| `POST` | `/apply` | Submit application |
| `GET` | `/apply` | List applications |
| `GET` | `/apply/{id}` | Get application by id |
| `PUT` | `/apply` | Update application |

Create application example:

```json
{
  "resumeVersion": 1.0,
  "candidateId": "candidate-id",
  "jobId": "job-id",
  "date": "2026-06-13",
  "status": true
}
```

### Search Service Elastic

| Item | Detail |
| --- | --- |
| Module | `search-service-elastic` |
| Port | 8081 inside service, 8088 host mapping in Docker Compose |
| Persistence | Elasticsearch, Redis cache |
| Events consumed | `candidate-events`, `job-events` |
| Key source files | `SearchController`, `KafkaConsumerService`, `JobServiceImpl`, `CandidateServiceImpl`, `ElasticConfig`, `RedisConfig` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/job/all?title=<text>` | Search jobs by title query |
| `GET` | `/job/{jobId}` | Get indexed job by id |
| `GET` | `/candidate/all?fullName=<text>` | Search candidates by name query |
| `GET` | `/candidate/{candidateId}` | Get indexed candidate by id |
| `GET` | `/test/job/save` | Test endpoint to save a sample job |
| `GET` | `/test/candidate/save` | Test endpoint to save a sample candidate |

### Notification Service

| Item | Detail |
| --- | --- |
| Module | `notification-service` |
| Port | 8087 |
| External integration | Gmail SMTP |
| Events consumed | `notification-events` |
| Key source files | `NotificationController`, `EmailSenderService`, `NotificationConsumerService` |

APIs:

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/notification/candidate/send-email` | Send email to candidate |
| `POST` | `/notification/recruiter/send-email` | Send email to recruiter |

Email example:

```json
{
  "email": "recipient@example.com",
  "subject": "Profile Created",
  "message": "Your profile has been created successfully."
}
```

## 8. Database Documentation

### MySQL Schema

Auth service owns MySQL database `auth-db`.

Primary JPA entity:

| Entity | Table | Fields |
| --- | --- | --- |
| `User` | Usually generated as `user` or `users` depending on JPA naming settings | `id`, `username`, `password` |
| `User.roles` | `users_roles` | `user_id`, `roles` |

The `username` column is unique. Passwords are stored using BCrypt.

JaVers SQL audit tables may also be created by the JaVers starter, for example commit, global id, and snapshot tables.

No stored procedures or SQL functions were found in the source code.

### MongoDB Collections

| Service | Database | Collection | Fields |
| --- | --- | --- | --- |
| Candidate | `candidate-db` | `Candidate` | `candidateID`, `fullName`, `email`, `summary`, `skillDesc`, `address` |
| Job | `job-db` | `Job` | `jobId`, `title`, `description`, `position`, `category`, `skills` |
| Recruiter | `recruiter-db` | `Recruiter` | `recruiterId`, `name`, `email`, `phone`, `recruiterCompany`, `companies` |
| Recruiter | `recruiter-db` | `Company` | `companyId`, `name`, `recruiters` |
| Application | `application-db` | `Application` | `id`, `resumeVersion`, `candidateId`, `jobId`, `date`, `version`, `status` |

Relationships:

| Relationship | Implementation |
| --- | --- |
| Recruiter to Company | Mongo `@DBRef List<Company>` |
| Company to Recruiter | Mongo `@DBRef List<Recruiter>` with JSON ignored getter/setter |
| Application to Candidate | Stores `candidateId` as scalar value |
| Application to Job | Stores `jobId` as scalar value |

Indexes:

| Collection | Index |
| --- | --- |
| `Application` | `resumeVersion` has `@Indexed(unique = true)` |
| Mongo repositories | Service-specific generated `_id` index |

### Elasticsearch Indices

| Index | Entity | Fields |
| --- | --- | --- |
| `job_index` | `JobEntity` | `jobId`, `title`, `description` |
| `candidate_index` | `CandidateEntity` | `candidateId`, `fullName`, `summary`, `address`, `skills` |

Search behavior:

| Query | Implementation |
| --- | --- |
| Job search | Query string search over `job_index` with title query |
| Candidate search | Query string search over `candidate_index` with full name query |

### Redis Cache

The active search service uses Redis through Spring Cache.

| Cache | Key | Purpose |
| --- | --- | --- |
| `jobs` | Job title or job id depending on method | Cache job search/get results |
| `candidates` | Candidate full name or candidate id depending on method | Cache candidate search/get results |

The Redis configuration uses JSON serialization and disables null value caching.

### Optimization Notes

Recommended future improvements:

1. Add compound index for applications on `{candidateId, jobId}` to enforce duplicate prevention at database level.
2. Review `resumeVersion` as a unique field because multiple candidates may realistically have the same resume version number.
3. Add explicit Elasticsearch mappings for searchable text fields and keyword IDs.
4. Add database migration tooling for MySQL and controlled MongoDB index creation.
5. Add pagination to list endpoints and search endpoints.

## 9. Security Implementation

### Authentication and Authorization

Authentication is implemented in `auth-service`:

1. User submits `email` and `password` to `/auth/login`.
2. Spring Security `AuthenticationManager` validates credentials.
3. `JwtTokenProvider` creates an HS256 JWT.
4. JWT contains `userId`, `username`, and serialized roles.
5. Client passes the JWT as `Authorization: Bearer <token>` to protected services.

### Spring Security Configuration

`auth-service` permits:

| Path | Access |
| --- | --- |
| `/` | Public |
| `/actuator/**` | Public |
| `/auth/**` | Public |
| `/v3/api-docs/**` | Public |
| `/swagger-ui/**` | Public |
| `/swagger-ui.html` | Public |

Other auth-service endpoints require authentication.

Domain services include the shared `JwtTokenFilter` from `proj3-common-module` and validate incoming bearer tokens using the configured `JWT_SECRET_KEY`.

### JWT Implementation

| Component | Source |
| --- | --- |
| Token creation | `auth-service/.../JwtTokenProvider.java` |
| Token parsing | `proj3-common-module/.../JwtTokenParser.java` |
| Servlet filter | `proj3-common-module/.../JwtTokenFilter.java` |
| User details | `proj3-common-module/.../CustomUserDetails.java` |

Token properties:

| Property | Value |
| --- | --- |
| Algorithm | HS256 |
| Secret | Base64-decoded value of `JWT_SECRET_KEY` |
| Default expiration | `86400` seconds |
| Roles claim | JSON string containing roles |

### OAuth

No OAuth provider integration was found in the source code.

### Encryption and SSL

No application-level SSL/TLS configuration was found in the active service YAML. For production, terminate TLS at the ingress, load balancer, API Gateway, or service mesh, and use secure internal communication where required.

### Security Hardening Recommendations

1. Replace development defaults for JWT, DB, Redis, SMTP, Grafana, and Mongo credentials.
2. Restrict CORS origins to approved frontend hostnames.
3. Protect Actuator endpoints in non-local environments.
4. Add authorization checks by role for write operations.
5. Use HTTPS/TLS in production.
6. Validate request DTOs with `jakarta.validation` or `javax.validation`.
7. Add global exception handling to avoid leaking stack traces.

## 10. Messaging and Integration

### Kafka Topics

| Topic | Purpose | Producer | Consumer |
| --- | --- | --- | --- |
| `candidate-events` | Candidate profile indexing | Candidate service | Search service |
| `job-events` | Job indexing | Job service | Search service |
| `notification-events` | Email notifications | Candidate service, Job service | Notification service |
| `application-events` | Request job existence validation | Application service | Job service |
| `application-response-events` | Respond with job existence result | Job service | Application service |

### Kafka Payloads

Shared payload classes live in `proj3-common-module`:

| Class | Purpose |
| --- | --- |
| `CandidateDTO` | Candidate profile event/API data |
| `JobDTO` | Job event/API data |
| `EmailDto` | Email notification payload |
| `JobRequest` | Application service asks job service to validate a job |
| `ApplicationResponse` | Job service responds with job existence status |

### Redis Usage

Redis is used by `search-service-elastic` for Spring Cache. It caches search results and entity reads for job and candidate projections.

### Elasticsearch Implementation

The active search service consumes Kafka events and writes to Elasticsearch:

| Event | Elasticsearch action |
| --- | --- |
| `CandidateDTO` from `candidate-events` | Map to `CandidateEntity`, save in `candidate_index` |
| `JobDTO` from `job-events` | Map to `JobEntity`, save in `job_index` |

### External API Integrations

| Integration | Implementation |
| --- | --- |
| Gmail SMTP | `notification-service` uses `JavaMailSender` |
| Spring Boot Admin | Clients register via admin client configuration |
| Eureka | Services register through Spring Cloud Netflix Eureka |
| Prometheus | Scrapes Actuator Prometheus endpoint |
| Grafana | Provisioned datasource and dashboard under `monitoring/grafana` |
| Zipkin | Sleuth Zipkin dependency exists; export disabled by default unless `ZIPKIN_ENABLED=true` |

## 11. API Documentation

### Swagger/OpenAPI

Springdoc is configured in active services. Typical URLs:

| Service | Swagger UI | OpenAPI JSON |
| --- | --- | --- |
| Auth | `http://localhost:8070/swagger-ui.html` | `http://localhost:8070/v3/api-docs` |
| Candidate | `http://localhost:8082/swagger-ui.html` | `http://localhost:8082/v3/api-docs` |
| Job | `http://localhost:8083/swagger-ui.html` | `http://localhost:8083/v3/api-docs` |
| Recruiter | `http://localhost:8084/swagger-ui.html` | `http://localhost:8084/v3/api-docs` |
| Application | `http://localhost:8085/swagger-ui.html` | `http://localhost:8085/v3/api-docs` |
| Search | `http://localhost:8088/swagger-ui.html` | `http://localhost:8088/v3/api-docs` |
| Notification | `http://localhost:8087/swagger-ui.html` | `http://localhost:8087/v3/api-docs` |

### Sample API Flow

Register:

```powershell
curl -X POST http://localhost:8070/auth/create-user `
  -H "Content-Type: application/json" `
  -d "{\"email\":\"candidate@example.com\",\"password\":\"Password123\"}"
```

Login:

```powershell
curl -X POST http://localhost:8070/auth/login `
  -H "Content-Type: application/json" `
  -d "{\"username\":\"candidate@example.com\",\"password\":\"Password123\"}"
```

Create candidate:

```powershell
curl -X POST http://localhost:8082/create-candidate-profile `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"fullName\":\"Jane Candidate\",\"email\":\"jane@example.com\",\"summary\":\"Java engineer\",\"skillDesc\":\"Java, Spring Boot\",\"address\":\"Chicago\"}"
```

Create job:

```powershell
curl -X POST http://localhost:8083/create `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"title\":\"Java Developer\",\"description\":\"Build APIs\",\"position\":\"Backend\",\"category\":\"Engineering\",\"skills\":[\"Java\",\"Spring Boot\"]}"
```

Apply to job:

```powershell
curl -X POST http://localhost:8085/apply `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"resumeVersion\":1.0,\"candidateId\":\"<candidate-id>\",\"jobId\":\"<job-id>\",\"date\":\"2026-06-13\",\"status\":true}"
```

Search jobs:

```powershell
curl "http://localhost:8088/job/all?title=Java" -H "Authorization: Bearer <token>"
```

### Error Handling

Current behavior:

| Area | Behavior |
| --- | --- |
| Authentication failures | Spring Security returns standard unauthorized response |
| JWT parsing | Shared parser sets request attributes such as `expired` or `invalid` and logs validation failures |
| Search missing entity | Search service throws `NotFoundException` |
| Repository missing entity | Several services use default runtime exceptions or `Optional.get()` behavior |
| Kafka listener errors | Listener containers use Spring Kafka error handling configuration where defined |

Recommended improvement: add a shared `@ControllerAdvice` error model with stable fields:

```json
{
  "timestamp": "2026-06-13T10:15:30Z",
  "status": 404,
  "error": "NOT_FOUND",
  "message": "Job not found",
  "path": "/job/123"
}
```

## 12. Commands Reference

### Maven

```powershell
mvn clean
mvn test
mvn clean package
mvn clean install -DskipTests
mvn -pl candidate-service test
mvn -pl candidate-service -am clean package
```

### Docker

```powershell
docker compose config --quiet
docker compose build
docker compose up -d --build
docker compose ps
docker compose logs -f
docker compose logs -f job-service
docker compose restart search-service-elastic
docker compose down
```

### Kubernetes

```powershell
kubectl get pods
kubectl get svc
kubectl get deployment
kubectl logs deployment/auth-service
kubectl describe pod <pod-name>
kubectl apply -f k8s/cores
kubectl apply -f k8s/services
kubectl delete -f k8s/services
kubectl delete -f k8s/cores
```

### Database

MySQL:

```powershell
mysql -h localhost -P 3306 -u root -proot auth-db
```

MongoDB:

```powershell
mongosh "mongodb://mongo:mongo@localhost:27018/candidate-db?authSource=admin"
```

Redis:

```powershell
redis-cli -h localhost -p 6380 -a redis-pass ping
```

Elasticsearch:

```powershell
curl http://localhost:9200/_cluster/health
curl http://localhost:9200/_cat/indices?v
```

Kafka:

```powershell
docker compose exec kafka kafka-topics --bootstrap-server kafka:29092 --list
docker compose exec kafka kafka-console-consumer --bootstrap-server kafka:29092 --topic job-events --from-beginning
```

### Monitoring

```powershell
curl http://localhost:8070/actuator/health
curl http://localhost:8082/actuator/prometheus
curl http://localhost:9091/-/healthy
curl http://localhost:9200/_cluster/health
```

Useful dashboards:

| Tool | URL | Credentials |
| --- | --- | --- |
| Eureka | `http://localhost:8761` | None |
| Spring Boot Admin | `http://localhost:9090` | None by default |
| React operations dashboard | `http://localhost:3000` | None |
| Kafdrop | `http://localhost:9000` | None |
| Prometheus | `http://localhost:9091` | None |
| Grafana | `http://localhost:3001` | `admin` / `admin` |
| Zipkin | `http://localhost:9411` | None |

## 13. Troubleshooting Guide

### Service Does Not Start

Checklist:

1. Confirm required port is free.
2. Confirm Docker infrastructure containers are up.
3. Check service log in `logs/<service>.log`.
4. Check `/actuator/health`.
5. Verify environment variables for DB, Kafka, Redis, Elasticsearch, and JWT.

Commands:

```powershell
docker compose ps
docker compose logs -f mysql
docker compose logs -f kafka
Get-Content logs\candidate-service.log -Tail 200
```

### Eureka Does Not Show a Service

Possible causes:

| Cause | Resolution |
| --- | --- |
| Service did not start | Check local service log |
| Wrong Eureka URL | Set `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/` |
| Eureka not ready | Start Eureka before dependent services |
| Network mismatch in Docker | Use Compose service DNS name `eureka-server` inside containers |

### Kafka Events Not Consumed

Checklist:

1. Confirm Kafka and Zookeeper are running.
2. Confirm topic names match environment variables.
3. Confirm `KAFKA_ENABLE_LISTENERS=true`.
4. Open Kafdrop at `http://localhost:9000`.
5. Check consumer group lag.

Common local issue: services running on host should use `localhost:9092`; services inside Docker Compose should use `kafka:29092`.

### Search Results Missing

Possible causes:

| Cause | Resolution |
| --- | --- |
| Kafka event not produced | Check candidate/job service logs |
| Search consumer disabled | Set `KAFKA_ENABLE_LISTENERS=true` |
| Elasticsearch unavailable | Check `http://localhost:9200/_cluster/health` |
| Cache stale | Restart search service or clear Redis cache |
| Query too specific | Try broader title/name text |

### MySQL Connection Failure

Check:

```powershell
docker compose logs -f mysql
mysql -h localhost -P 3306 -u root -proot auth-db
```

Ensure `MYSQL_URL`, `MYSQL_PORT`, `MYSQL_DB_NAME`, `MYSQL_USERNAME`, and `MYSQL_PASSWORD` are correct.

### Mongo Connection Failure

Check:

```powershell
docker compose logs -f mongodb
mongosh "mongodb://mongo:mongo@localhost:27018/admin"
```

For host services, use `localhost:27018`. For Compose services, use `mongodb:27017`.

### Email Not Sent

Possible causes:

| Cause | Resolution |
| --- | --- |
| Missing SMTP username/password | Set `MAIL_USERNAME` and `MAIL_PASSWORD` |
| Gmail blocks password auth | Use an app password where required |
| Wrong port | Default config uses SSL port `465` |
| Notification topic not consumed | Check Kafka listener logs |

### React App Issues

```powershell
cd ops-dashboard-ui
npm install
npm run build
npm run dev
```

If port 3000 is busy, stop the existing dev server or change the Vite port.

## 14. Monitoring and Maintenance

### Health Checks

Every active Spring Boot service exposes Actuator health:

```text
http://localhost:<port>/actuator/health
```

Common endpoints:

| Endpoint | Purpose |
| --- | --- |
| `/actuator/health` | Liveness/readiness style health |
| `/actuator/info` | Application info if configured |
| `/actuator/metrics` | Metric names |
| `/actuator/prometheus` | Prometheus scrape format |
| `/actuator/logfile` | Log file endpoint when configured |
| `/actuator/mappings` | Request mappings |
| `/actuator/env` | Environment values, protect in production |

### Logging Strategy

Services write external logs using:

```yaml
logging:
  file:
    name: ${LOG_FILE:logs/${spring.application.name}.log}
```

Local logs are stored under `logs/`. In Docker Compose, logs are also available through `docker compose logs`.

Production recommendation:

1. Write logs to stdout/stderr in containers.
2. Use centralized collection such as Loki, ELK, CloudWatch, or OpenTelemetry Collector.
3. Include trace IDs and service names in log patterns.
4. Protect sensitive data in logs.

### Metrics and Monitoring

Monitoring stack:

| Component | Role |
| --- | --- |
| Actuator | Exposes service health and metrics |
| Micrometer Prometheus registry | Renders metrics in Prometheus format |
| Prometheus | Scrapes service metrics |
| Grafana | Displays provisioned dashboards |
| Spring Boot Admin | Operational view of registered services |
| Zipkin | Trace viewer when tracing export is enabled |

Grafana:

```text
URL: http://localhost:3001
Username: admin
Password: admin
```

### Backup and Recovery

Recommended backup targets:

| Store | Backup approach |
| --- | --- |
| MySQL | `mysqldump`, managed DB snapshot, point-in-time recovery |
| MongoDB | `mongodump`, managed snapshot |
| Elasticsearch | Snapshot repository |
| Redis | RDB/AOF if cache persistence is required |
| Kafka | Topic retention and broker volume backup if events must be recoverable |

Local examples:

```powershell
docker compose exec mysql mysqldump -uroot -proot auth-db > auth-db-backup.sql
docker compose exec mongodb mongodump --username mongo --password mongo --authenticationDatabase admin --db candidate-db --out /tmp/mongo-backup
```

## 15. Developer User Manual

### Code Structure

Most backend services follow this shape:

```text
<service>/
  Dockerfile
  pom.xml
  src/main/java/...
    config/
    controller/
    dto/
    entity/ or model/
    repository/
    service/
    listener/ or kafka/
  src/main/resources/
    application.yml
  src/test/
```

Shared code lives in:

```text
proj3-common-module/src/main/java/com/swa/proj3commonmodule
```

React operations UI:

```text
ops-dashboard-ui/
  package.json
  index.html
  src/
```

### Package Structure

Typical package responsibilities:

| Package | Responsibility |
| --- | --- |
| `controller` | REST endpoint definitions |
| `service` | Business logic |
| `repository` | Spring Data persistence access |
| `entity` or `model` | JPA/Mongo/Elasticsearch domain model |
| `dto` | API and event transfer objects |
| `config` | Security, Kafka, Redis, Elasticsearch, app config |
| `listener` or Kafka service | Kafka consumers |

### Design Patterns Used

| Pattern | Usage |
| --- | --- |
| Controller-Service-Repository | REST endpoint to business logic to persistence |
| DTO mapping | Separate API/event payload from persistence model |
| Database per service | Each domain service owns its persistence |
| Event-driven integration | Kafka connects profile/job/application/notification/search flows |
| Service discovery | Eureka registration and lookup metadata |
| Cache-aside via annotations | Search service caches with Redis through Spring Cache |
| Audit trail | JaVers repository auditing |
| Shared kernel | Common DTO and JWT code in `proj3-common-module` |

### Development Workflow

1. Create or checkout a feature branch from `develop`.
2. Run `mvn test` before changing behavior.
3. Make focused changes in the owning service.
4. Add or update unit/controller/repository tests.
5. Run service-specific tests with `mvn -pl <module> test`.
6. Run full test suite with `mvn test`.
7. Start local infra with Docker Compose or scripts.
8. Validate API manually with Postman or curl.
9. Update documentation if APIs, config, or operations behavior changes.
10. Open pull request into `develop`.

### Coding Standards

Recommended standards based on existing code:

1. Keep controllers thin and move business rules to services.
2. Keep repository interfaces focused on query methods.
3. Keep DTOs in service modules unless shared across Kafka/service boundaries.
4. Put shared cross-service DTOs and filters in `proj3-common-module`.
5. Use constructor injection for new code.
6. Use validation annotations on request DTOs for new APIs.
7. Add `@ControllerAdvice` for predictable errors.
8. Avoid service-to-service database access.
9. Use topic names and external connection details from environment variables.
10. Keep tests fast and isolated.

### How to Add a New Microservice

1. Create a new Spring Boot module directory.
2. Add its module entry to root `pom.xml`.
3. Add dependencies for web, actuator, Eureka client, admin client, security, and any persistence/messaging requirements.
4. Add `application.yml` with:
   - `spring.application.name`
   - `server.port`
   - Eureka default zone
   - Spring Boot Admin client URL
   - Actuator exposure
   - Springdoc paths
   - JWT secret configuration if protected
5. Add main application class with `@SpringBootApplication`.
6. Add controllers, services, repositories, entities, and DTOs.
7. If secured, register/use shared `JwtTokenFilter`.
8. Add tests for context, controller, service, and repository behavior.
9. Add Dockerfile.
10. Add the service to `docker-compose.yml`.
11. Add Kubernetes manifests under `k8s/services`.
12. Add Prometheus scrape target if needed.
13. Add Postman examples.
14. Update this documentation.

### How to Add a New API

1. Define request/response DTOs.
2. Add validation annotations to request DTOs.
3. Add service method and tests.
4. Add controller method with proper HTTP method and status code.
5. Add repository query only if needed.
6. Update OpenAPI annotations if custom descriptions are required.
7. Add Postman request.
8. Add error handling path for invalid/missing records.
9. Run `mvn -pl <module> test`.

### How to Create Database Migrations

Current state:

| Database | Current approach |
| --- | --- |
| MySQL | Hibernate `ddl-auto=update` in development |
| MongoDB | Spring Data documents and indexes |
| Elasticsearch | Indexes created by save/index operations |

No Flyway, Liquibase, Mongock, or equivalent migration framework is currently active.

Recommended MySQL migration approach:

1. Add Flyway to `auth-service`.
2. Set `spring.jpa.hibernate.ddl-auto=validate` outside local development.
3. Create migration files under `auth-service/src/main/resources/db/migration`.
4. Name migrations like `V1__create_users.sql`.

Recommended Mongo migration approach:

1. Add Mongock or a controlled startup migration component.
2. Define indexes explicitly.
3. Keep migration classes idempotent.
4. Test against a clean Mongo instance and an upgraded instance.

### Testing Guidelines

1. Unit test service logic with Mockito.
2. Controller test REST contracts with `MockMvc` or Spring Boot test slices.
3. Repository test persistence behavior with embedded/test containers or mocked repositories where appropriate.
4. Kafka tests should verify payload type, topic name, and listener behavior.
5. Security tests should cover missing, invalid, expired, and valid JWTs.
6. Add integration tests for application-to-job Kafka validation flow.
7. Keep external services disabled or mocked for unit tests.

## 16. Testing Documentation

### Current Test Coverage Areas

The repository contains test classes for:

| Module | Test coverage themes |
| --- | --- |
| `proj3-common-module` | Context and JWT parser |
| `auth-service` | Controller, repository, service, context |
| `candidate-service` | Controller, repository, service, context |
| `job-service` | Controller, repository, service, context |
| `recruiter-service` | Controller, repository, service, context |
| `application-service` | Controller, repository, service, context |
| `notification-service` | Controller, email sender, context |
| `search-service-elastic` | Controller, context |

Latest verified local run in this workspace:

```text
Tests run: 71
Failures: 0
Errors: 0
Skipped: 0
```

### Unit Testing

Run all tests:

```powershell
mvn test
```

Run one module:

```powershell
mvn -pl auth-service test
mvn -pl candidate-service test
```

Run one test class:

```powershell
mvn -pl auth-service -Dtest=AuthenticationServiceImplTest test
```

### Integration Testing

Recommended integration scenarios:

| Scenario | Expected result |
| --- | --- |
| Register and login | JWT is returned and accepted by protected services |
| Create candidate | Candidate saved in Mongo and `candidate-events` produced |
| Create job | Job saved in Mongo and `job-events` produced |
| Search indexing | Search service consumes events and documents become searchable |
| Application flow | Application publishes job validation request and receives response |
| Notification flow | Notification event triggers email send attempt |

### Postman Collection

Included files:

| File | Purpose |
| --- | --- |
| `postman/SWA_Microservices.postman_collection.json` | API request collection |
| `postman/SWA_Local.postman_environment.json` | Local variables and service URLs |

The collection includes auth, candidate, job, recruiter, application, notification, search, health, and OpenAPI requests. The login request stores a bearer token for later requests.

### API Test Scenarios

Minimum smoke suite:

1. `GET /actuator/health` for each service.
2. Register user.
3. Login and store JWT.
4. Create candidate profile.
5. Create job.
6. Search candidate by full name.
7. Search job by title.
8. Create application.
9. Confirm Kafka topics have messages.
10. Confirm Spring Boot Admin shows services as UP.

## 17. Operational Flow

### End-to-End Business Flow

```mermaid
sequenceDiagram
    participant User as API Client
    participant Auth as auth-service
    participant Candidate as candidate-service
    participant Job as job-service
    participant App as application-service
    participant Kafka as Kafka
    participant Search as search-service-elastic
    participant Notify as notification-service
    participant ES as Elasticsearch
    participant Mail as SMTP

    User->>Auth: POST /auth/create-user
    Auth-->>User: UserDTO
    User->>Auth: POST /auth/login
    Auth-->>User: JWT

    User->>Candidate: POST /create-candidate-profile
    Candidate->>Kafka: CandidateDTO to candidate-events
    Candidate->>Kafka: EmailDto to notification-events
    Kafka->>Search: CandidateDTO
    Search->>ES: Index candidate
    Kafka->>Notify: EmailDto
    Notify->>Mail: Send profile email

    User->>Job: POST /create
    Job->>Kafka: JobDTO to job-events
    Job->>Kafka: EmailDto to notification-events
    Kafka->>Search: JobDTO
    Search->>ES: Index job

    User->>App: POST /apply
    App->>Kafka: JobRequest to application-events
    Kafka->>Job: JobRequest
    Job->>Kafka: ApplicationResponse
    Kafka->>App: ApplicationResponse
    App-->>User: ServerResponse
```

### Request Processing Lifecycle

```mermaid
flowchart TD
    A[HTTP request] --> B[Spring Security filter chain]
    B --> C{Bearer JWT present?}
    C -->|Yes| D[JwtTokenFilter validates token]
    C -->|No| E[Public endpoint or unauthorized]
    D --> F[Controller]
    F --> G[Service business logic]
    G --> H[Repository or external client]
    G --> I[Kafka producer if event required]
    H --> J[Response DTO]
    I --> J
    J --> K[HTTP response]
```

### Service Interaction Diagram

```mermaid
flowchart LR
    subgraph ClientLayer[Client Layer]
        Postman[Postman]
        React[Ops Dashboard]
        Curl[curl/API client]
    end

    subgraph CoreServices[Core Services]
        Auth[Auth]
        Candidate[Candidate]
        Job[Job]
        Recruiter[Recruiter]
        Application[Application]
        Search[Search Elastic]
        Notification[Notification]
    end

    subgraph Infra[Infrastructure]
        MySQL[(MySQL)]
        Mongo[(MongoDB)]
        Kafka[(Kafka)]
        Redis[(Redis)]
        ES[(Elasticsearch)]
        SMTP[SMTP]
    end

    Postman --> CoreServices
    React --> CoreServices
    Curl --> CoreServices
    Auth --> MySQL
    Candidate --> Mongo
    Job --> Mongo
    Recruiter --> Mongo
    Application --> Mongo
    Candidate --> Kafka
    Job --> Kafka
    Application --> Kafka
    Kafka --> Search
    Kafka --> Notification
    Search --> Redis
    Search --> ES
    Notification --> SMTP
```

### Deployment Topology

```mermaid
flowchart TB
    subgraph LocalHost[Developer Machine]
        Browser[Browser]
        Maven[Maven build]
        Node[Node/Vite]
    end

    subgraph DockerCompose[Docker Compose]
        MySQL[(MySQL)]
        Mongo[(MongoDB)]
        Kafka[(Kafka/Zookeeper)]
        Redis[(Redis)]
        ES[(Elasticsearch)]
        Zipkin[Zipkin]
        Prom[Prometheus]
        Grafana[Grafana]
        Kafdrop[Kafdrop]
        Services[Spring Boot service containers]
    end

    Browser --> Node
    Browser --> Services
    Browser --> Grafana
    Browser --> Kafdrop
    Services --> MySQL
    Services --> Mongo
    Services --> Kafka
    Services --> Redis
    Services --> ES
    Prom --> Services
```

## 18. Known Gaps and Handover Notes

| Area | Note |
| --- | --- |
| API Gateway | No active API Gateway module exists. Clients use direct service ports or Kubernetes ingress. |
| CI workflow | `.github/workflows/maven.yml` appears to contain a stray `=======` line and skips tests. |
| Error handling | No shared global error response model is implemented across all services. |
| Secrets | Development defaults are present in configuration and Compose files. Move secrets to protected storage for production. |
| Actuator exposure | Many Actuator endpoints are exposed for local convenience. Restrict in production. |
| Application status flow | `ApplicationListener` sets application status to `false` when job is found; review this business rule before production handover. |
| Application indexes | `resumeVersion` is unique; consider replacing or supplementing with `{candidateId, jobId}` uniqueness. |
| Migrations | No formal database migration framework is configured. |
| Search services | `search-service-elastic` is active. `search-service` is legacy/inactive and Cassandra-based. |
| Docker readiness | `depends_on` controls startup order but not full readiness. Services may need retries during cold startup. |
| Logs | Runtime logs under `logs/` are generated locally. Consider ignoring generated logs in source control. |
| Authorization | Authentication exists, but endpoint-level role authorization is limited in the current implementation. |
| OAuth | Not implemented. |
| SSL/TLS | Not implemented at service level. Use ingress/load balancer TLS termination for production. |
