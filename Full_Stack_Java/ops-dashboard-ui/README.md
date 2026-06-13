# SWA Ops Dashboard UI

React/Vite dashboard for the local microservices stack.

## Commands

```powershell
npm install
npm run dev
```

Default URL:

```text
http://localhost:3000
```

The app reads service health and metrics from the Spring Boot Actuator endpoints exposed by the backend services. Override the host when needed:

```powershell
$env:VITE_API_HOST="http://localhost"
npm run dev
```

Tool links:

- Spring Boot Admin: `http://localhost:9090`
- Eureka: `http://localhost:8761`
- Grafana: `http://localhost:3001`
- Prometheus: `http://localhost:9091`
- Zipkin: `http://localhost:9411`
- Kafdrop: `http://localhost:9000`
