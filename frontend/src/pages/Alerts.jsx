import { useEffect, useState } from "react";
import { api } from "../api";
import { RiskBar, RuleHits, SeverityBadge } from "../components/Badges";
import { rupees, when } from "../format";

export default function Alerts() {
  const [status, setStatus] = useState("OPEN");
  const [alerts, setAlerts] = useState(null);
  const [notes, setNotes] = useState({});
  const [msg, setMsg] = useState("");

  const load = () => api(`/alerts${status ? `?status=${status}` : ""}`).then(setAlerts).catch((e) => setMsg(e.message));
  useEffect(() => { setAlerts(null); load(); }, [status]);

  const resolve = async (id, decision) => {
    try {
      await api(`/alerts/${id}/resolve`, { method: "POST", body: { status: decision, note: notes[id] || "" } });
      setMsg(decision === "CONFIRMED_FRAUD" ? `Alert #${id} confirmed as fraud - device added to the blocklist.`
        : `Alert #${id} closed as a false positive.`);
      load();
    } catch (e) { setMsg(e.message); }
  };

  return (
    <div>
      <div className="page-head">
        <div><h1>Alert queue</h1><p className="muted">Payments the engine held or blocked. Confirming fraud blocklists the device automatically.</p></div>
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="OPEN">Open</option><option value="CONFIRMED_FRAUD">Confirmed fraud</option>
          <option value="FALSE_POSITIVE">False positives</option><option value="">All</option>
        </select>
      </div>
      {msg && <div className="notice">{msg}</div>}
      {!alerts ? <p className="muted">Loading…</p> : alerts.length === 0 ? <div className="card muted">Nothing here. 🎉</div> : alerts.map((a) => {
        const t = a.transaction;
        return (
          <div key={a.id} className={`card alert sev-${a.severity}`}>
            <div className="alert-head">
              <div><SeverityBadge value={a.severity} /> <b>{rupees(t.amount)}</b> at <b>{t.merchant}</b> by {t.customer}
                <div className="small muted">Alert #{a.id} · {when(a.createdAt)} · {t.channel} · {t.city}, {t.country} · device {t.deviceId} · engine decision: {t.decision}</div></div>
              <div style={{ minWidth: 140 }}><RiskBar score={t.riskScore} /></div>
            </div>
            <RuleHits hits={t.ruleHits} />
            {a.status === "OPEN" ? (
              <div className="alert-actions">
                <input placeholder="Note (optional), e.g. 'customer confirmed by phone'" value={notes[a.id] || ""}
                       onChange={(e) => setNotes({ ...notes, [a.id]: e.target.value })} />
                <button className="btn danger small" onClick={() => resolve(a.id, "CONFIRMED_FRAUD")}>Confirm fraud</button>
                <button className="btn ghost small" onClick={() => resolve(a.id, "FALSE_POSITIVE")}>False positive</button>
              </div>
            ) : (
              <div className="small muted">{a.status.replace("_", " ").toLowerCase()} by {a.resolvedBy} · {when(a.resolvedAt)}{a.note ? ` · "${a.note}"` : ""}</div>
            )}
          </div>
        );
      })}
    </div>
  );
}
