import { useEffect, useState } from "react";
import { api } from "../api";
import { when } from "../format";

export default function Audit() {
  const [rows, setRows] = useState([]);
  useEffect(() => { api("/audit").then(setRows).catch(() => {}); }, []);
  return (
    <div>
      <h1>Audit log</h1>
      <p className="muted">Every login, payment decision, alert resolution and blocklist change, newest first.</p>
      <div className="card">
        <table>
          <thead><tr><th>When</th><th>Who</th><th>Action</th><th>Details</th></tr></thead>
          <tbody>{rows.map((r) => <tr key={r.id}><td>{when(r.createdAt)}</td><td>{r.actor}</td><td><code>{r.action}</code></td><td>{r.details}</td></tr>)}</tbody>
        </table>
      </div>
    </div>
  );
}
