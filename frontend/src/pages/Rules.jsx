import { useEffect, useState } from "react";
import { api } from "../api";
import { ruleLabel } from "../format";

export default function Rules() {
  const [data, setData] = useState(null);
  useEffect(() => { api("/rules").then(setData).catch(() => {}); }, []);
  if (!data) return <p className="muted">Loading…</p>;
  return (
    <div>
      <h1>How the fraud engine decides</h1>
      <p className="muted">Each rule that fires adds points to a 0-100 risk score. Score ≥ {data.blockThreshold}: blocked.
        Score ≥ {data.reviewThreshold}: held for an analyst. Otherwise approved. Several weak signals together can block a payment
        that no single rule would.</p>
      <div className="rules">{data.rules.map((r) => (
        <div key={r.code} className="card"><h3>{ruleLabel(r.code)}</h3><p className="muted">{r.description}</p><code>{r.code}</code></div>
      ))}</div>
    </div>
  );
}
