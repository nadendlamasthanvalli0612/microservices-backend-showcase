import React, { useEffect, useMemo, useState } from "react";
import { createRoot } from "react-dom/client";
import {
  Activity,
  Bell,
  BriefcaseBusiness,
  ClipboardList,
  Database,
  ExternalLink,
  Gauge,
  GitBranch,
  History,
  Mail,
  Pause,
  Play,
  RefreshCw,
  Search,
  Server,
  Settings,
  ShieldCheck,
  UserRound,
  UsersRound
} from "lucide-react";
import "./styles.css";

const DEFAULT_HOST = import.meta.env.VITE_API_HOST || "http://localhost";
const REFRESH_MS = 15000;

const services = [
  {
    id: "eureka",
    name: "Eureka",
    role: "Service discovery",
    port: 8761,
    icon: GitBranch,
    audit: false,
    swagger: false
  },
  {
    id: "admin",
    name: "Admin",
    role: "Spring Boot Admin",
    port: 9090,
    icon: Server,
    audit: false,
    swagger: false
  },
  {
    id: "auth",
    name: "Auth",
    role: "Users, login, JWT",
    port: 8070,
    icon: ShieldCheck,
    audit: true
  },
  {
    id: "search",
    name: "Search",
    role: "Elasticsearch index",
    port: 8088,
    icon: Search,
    audit: false
  },
  {
    id: "candidate",
    name: "Candidate",
    role: "Candidate profiles",
    port: 8082,
    icon: UserRound,
    audit: true
  },
  {
    id: "job",
    name: "Job",
    role: "Jobs and validation",
    port: 8083,
    icon: BriefcaseBusiness,
    audit: true
  },
  {
    id: "recruiter",
    name: "Recruiter",
    role: "Recruiters, companies",
    port: 8084,
    icon: UsersRound,
    audit: true
  },
  {
    id: "application",
    name: "Application",
    role: "Candidate applications",
    port: 8085,
    icon: ClipboardList,
    audit: true
  },
  {
    id: "notification",
    name: "Notification",
    role: "Mail and events",
    port: 8087,
    icon: Mail,
    audit: false
  }
];

const tools = [
  { id: "admin", label: "Admin", url: "http://localhost:9090", icon: Server },
  { id: "eureka", label: "Eureka", url: "http://localhost:8761", icon: GitBranch },
  { id: "grafana", label: "Grafana", url: "http://localhost:3001", icon: Gauge },
  { id: "prometheus", label: "Prometheus", url: "http://localhost:9091", icon: Activity },
  { id: "zipkin", label: "Zipkin", url: "http://localhost:9411", icon: GitBranch },
  { id: "kafdrop", label: "Kafdrop", url: "http://localhost:9000", icon: Bell }
];

const tabs = ["services", "metrics", "audit", "links"];

function serviceUrl(service, path = "") {
  return `${DEFAULT_HOST}:${service.port}${path}`;
}

async function fetchJson(url, timeoutMs = 4500) {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch(url, { signal: controller.signal });
    const text = await response.text();
    let body = {};
    if (text) {
      body = JSON.parse(text);
    }
    return { ok: response.ok, status: response.status, body };
  } finally {
    window.clearTimeout(timeout);
  }
}

function valueFromMetric(metric) {
  const measurement = metric?.measurements?.find((entry) => entry.statistic === "VALUE");
  return typeof measurement?.value === "number" ? measurement.value : null;
}

async function readService(service) {
  const healthUrl = serviceUrl(service, "/actuator/health");
  const memoryUrl = serviceUrl(service, "/actuator/metrics/jvm.memory.used?tag=area:heap");
  const threadUrl = serviceUrl(service, "/actuator/metrics/jvm.threads.live");
  const result = {
    ...service,
    baseUrl: serviceUrl(service),
    healthUrl,
    health: "UNKNOWN",
    details: {},
    memoryBytes: null,
    liveThreads: null,
    checkedAt: new Date().toISOString(),
    error: null
  };

  try {
    const [health, memory, threads] = await Promise.allSettled([
      fetchJson(healthUrl),
      fetchJson(memoryUrl),
      fetchJson(threadUrl)
    ]);

    if (health.status === "fulfilled" && health.value.ok) {
      result.health = health.value.body.status || "UP";
      result.details = health.value.body.components || health.value.body.details || {};
    } else {
      result.health = "DOWN";
      result.error = health.reason?.message || `HTTP ${health.value?.status || "error"}`;
    }

    if (memory.status === "fulfilled" && memory.value.ok) {
      result.memoryBytes = valueFromMetric(memory.value.body);
    }

    if (threads.status === "fulfilled" && threads.value.ok) {
      result.liveThreads = valueFromMetric(threads.value.body);
    }
  } catch (error) {
    result.health = "DOWN";
    result.error = error.message;
  }

  return result;
}

function formatBytes(value) {
  if (!value && value !== 0) {
    return "-";
  }
  const units = ["B", "KB", "MB", "GB"];
  let size = value;
  let unitIndex = 0;
  while (size >= 1024 && unitIndex < units.length - 1) {
    size /= 1024;
    unitIndex += 1;
  }
  return `${size.toFixed(unitIndex === 0 ? 0 : 1)} ${units[unitIndex]}`;
}

function statusClass(status) {
  if (status === "UP") {
    return "ok";
  }
  if (status === "DOWN") {
    return "down";
  }
  return "unknown";
}

function openUrl(url) {
  window.open(url, "_blank", "noopener,noreferrer");
}

function App() {
  const [activeTab, setActiveTab] = useState("services");
  const [snapshots, setSnapshots] = useState([]);
  const [loading, setLoading] = useState(false);
  const [paused, setPaused] = useState(false);
  const [lastRefresh, setLastRefresh] = useState(null);

  const totals = useMemo(() => {
    const up = snapshots.filter((service) => service.health === "UP").length;
    const down = snapshots.filter((service) => service.health === "DOWN").length;
    const audited = services.filter((service) => service.audit).length;
    const heap = snapshots.reduce((total, service) => total + (service.memoryBytes || 0), 0);
    return { up, down, audited, heap };
  }, [snapshots]);

  async function refresh() {
    setLoading(true);
    const next = await Promise.all(services.map(readService));
    setSnapshots(next);
    setLastRefresh(new Date());
    setLoading(false);
  }

  useEffect(() => {
    refresh();
  }, []);

  useEffect(() => {
    if (paused) {
      return undefined;
    }
    const id = window.setInterval(refresh, REFRESH_MS);
    return () => window.clearInterval(id);
  }, [paused]);

  return (
    <main className="shell">
      <aside className="rail" aria-label="Primary">
        <div className="mark">
          <Activity size={24} />
        </div>
        {tabs.map((tab) => (
          <button
            key={tab}
            className={`railButton ${activeTab === tab ? "active" : ""}`}
            type="button"
            title={tab}
            onClick={() => setActiveTab(tab)}
          >
            {tab === "services" && <Server size={20} />}
            {tab === "metrics" && <Gauge size={20} />}
            {tab === "audit" && <History size={20} />}
            {tab === "links" && <ExternalLink size={20} />}
          </button>
        ))}
      </aside>

      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">SWA microservices</p>
            <h1>Operations Dashboard</h1>
          </div>
          <div className="actions">
            <button className="iconButton" type="button" title="Refresh" onClick={refresh}>
              <RefreshCw size={18} className={loading ? "spin" : ""} />
              <span>Refresh</span>
            </button>
            <button className="iconButton" type="button" title={paused ? "Resume" : "Pause"} onClick={() => setPaused((value) => !value)}>
              {paused ? <Play size={18} /> : <Pause size={18} />}
              <span>{paused ? "Resume" : "Pause"}</span>
            </button>
            <button className="iconOnly" type="button" title="Spring Boot Admin" onClick={() => openUrl("http://localhost:9090")}>
              <Settings size={19} />
            </button>
          </div>
        </header>

        <section className="summaryGrid" aria-label="Summary">
          <SummaryCard label="UP" value={totals.up} tone="good" />
          <SummaryCard label="DOWN" value={totals.down} tone={totals.down ? "bad" : "quiet"} />
          <SummaryCard label="Heap" value={formatBytes(totals.heap)} tone="info" />
          <SummaryCard label="JaVers" value={totals.audited} tone="audit" />
        </section>

        <div className="metaRow">
          <span>{lastRefresh ? lastRefresh.toLocaleTimeString() : "Pending"}</span>
          <span>{paused ? "Paused" : `Auto ${REFRESH_MS / 1000}s`}</span>
          <span>{DEFAULT_HOST}</span>
        </div>

        {activeTab === "services" && <ServicesView snapshots={snapshots} />}
        {activeTab === "metrics" && <MetricsView snapshots={snapshots} />}
        {activeTab === "audit" && <AuditView snapshots={snapshots} />}
        {activeTab === "links" && <LinksView />}
      </section>
    </main>
  );
}

function SummaryCard({ label, value, tone }) {
  return (
    <article className={`summary ${tone}`}>
      <span>{label}</span>
      <strong>{value}</strong>
    </article>
  );
}

function ServicesView({ snapshots }) {
  const data = snapshots.length ? snapshots : services.map((service) => ({ ...service, health: "UNKNOWN", baseUrl: serviceUrl(service) }));

  return (
    <section className="serviceGrid">
      {data.map((service) => {
        const Icon = service.icon;
        return (
          <article className="serviceCard" key={service.id}>
            <div className="serviceHead">
              <div className="serviceTitle">
                <div className="serviceIcon">
                  <Icon size={20} />
                </div>
                <div>
                  <h2>{service.name}</h2>
                  <p>{service.role}</p>
                </div>
              </div>
              <span className={`pill ${statusClass(service.health)}`}>{service.health}</span>
            </div>
            <dl className="serviceStats">
              <div>
                <dt>Port</dt>
                <dd>{service.port}</dd>
              </div>
              <div>
                <dt>Heap</dt>
                <dd>{formatBytes(service.memoryBytes)}</dd>
              </div>
              <div>
                <dt>Threads</dt>
                <dd>{service.liveThreads ?? "-"}</dd>
              </div>
            </dl>
            <div className="serviceActions">
              <button type="button" title="Open service" onClick={() => openUrl(service.baseUrl)}>
                <ExternalLink size={16} />
                <span>Service</span>
              </button>
              <button type="button" title="Open health" onClick={() => openUrl(`${service.baseUrl}/actuator/health`)}>
                <Activity size={16} />
                <span>Health</span>
              </button>
              <button type="button" title="Open metrics" onClick={() => openUrl(`${service.baseUrl}/actuator/metrics`)}>
                <Gauge size={16} />
                <span>Metrics</span>
              </button>
              {service.swagger !== false && (
                <button type="button" title="Open Swagger" onClick={() => openUrl(`${service.baseUrl}/swagger-ui.html`)}>
                  <ClipboardList size={16} />
                  <span>Swagger</span>
                </button>
              )}
            </div>
            {service.error && <p className="errorLine">{service.error}</p>}
          </article>
        );
      })}
    </section>
  );
}

function MetricsView({ snapshots }) {
  const sorted = [...snapshots].sort((a, b) => (b.memoryBytes || 0) - (a.memoryBytes || 0));
  const maxHeap = Math.max(...sorted.map((service) => service.memoryBytes || 0), 1);

  return (
    <section className="panelGrid">
      <article className="widePanel">
        <div className="panelHeader">
          <h2>Heap Pressure</h2>
          <button type="button" onClick={() => openUrl("http://localhost:3001/d/swa-microservices-overview")}>
            <ExternalLink size={16} />
            <span>Grafana</span>
          </button>
        </div>
        <div className="bars">
          {sorted.map((service) => (
            <div className="barRow" key={service.id}>
              <span>{service.name}</span>
              <div className="barTrack">
                <div className="barFill" style={{ width: `${Math.max(4, ((service.memoryBytes || 0) / maxHeap) * 100)}%` }} />
              </div>
              <strong>{formatBytes(service.memoryBytes)}</strong>
            </div>
          ))}
        </div>
      </article>

      <article className="widePanel">
        <div className="panelHeader">
          <h2>Actuator Index</h2>
          <button type="button" onClick={() => openUrl("http://localhost:9091/targets")}>
            <ExternalLink size={16} />
            <span>Prometheus</span>
          </button>
        </div>
        <div className="endpointList">
          {services.map((service) => (
            <button key={service.id} type="button" onClick={() => openUrl(serviceUrl(service, "/actuator"))}>
              <span>{service.name}</span>
              <code>{service.port}/actuator</code>
            </button>
          ))}
        </div>
      </article>
    </section>
  );
}

function AuditView({ snapshots }) {
  const audited = services.filter((service) => service.audit);
  return (
    <section className="panelGrid">
      <article className="widePanel">
        <div className="panelHeader">
          <h2>JaVers Repositories</h2>
          <span className="pill audit">{audited.length} enabled</span>
        </div>
        <div className="auditGrid">
          {audited.map((service) => {
            const state = snapshots.find((snapshot) => snapshot.id === service.id)?.health || "UNKNOWN";
            return (
              <div className="auditCard" key={service.id}>
                <Database size={20} />
                <div>
                  <h3>{service.name}</h3>
                  <p>{service.role}</p>
                </div>
                <span className={`pill ${statusClass(state)}`}>{state}</span>
              </div>
            );
          })}
        </div>
      </article>

      <article className="widePanel">
        <div className="panelHeader">
          <h2>Audit Stores</h2>
        </div>
        <div className="auditStores">
          <div>
            <strong>MySQL</strong>
            <span>auth-db: jv_commit, jv_commit_property, jv_snapshot</span>
          </div>
          <div>
            <strong>MongoDB</strong>
            <span>service databases: jv_head_id, jv_snapshots</span>
          </div>
        </div>
      </article>
    </section>
  );
}

function LinksView() {
  return (
    <section className="linksGrid">
      {tools.map((tool) => {
        const Icon = tool.icon;
        return (
          <button className="toolCard" key={tool.id} type="button" onClick={() => openUrl(tool.url)}>
            <Icon size={22} />
            <span>{tool.label}</span>
            <code>{tool.url.replace("http://", "")}</code>
            <ExternalLink size={16} />
          </button>
        );
      })}
    </section>
  );
}

createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
