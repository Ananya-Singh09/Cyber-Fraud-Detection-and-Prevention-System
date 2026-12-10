import { useEffect, useState } from "react";
import { api } from "../api";
import { useAuth } from "../auth";
import { when } from "../format";

export default function Blocklist() {
  const { user } = useAuth();
  const admin = user.role === "ADMIN";
  const [items, setItems] = useState([]);
  const [form, setForm] = useState({ type: "MERCHANT", value: "", reason: "" });
  const [msg, setMsg] = useState("");
  const load = () => api("/blocklist").then(setItems).catch((e) => setMsg(e.message));
  useEffect(() => { load(); }, []);

  const add = async (e) => {
    e.preventDefault();
    try { await api("/blocklist", { method: "POST", body: form }); setForm({ ...form, value: "", reason: "" }); setMsg(""); load(); }
    catch (err) { setMsg(err.message); }
  };
  const remove = async (id) => { await api(`/blocklist/${id}`, { method: "DELETE" }).catch((e) => setMsg(e.message)); load(); };

  return (
    <div>
      <h1>Blocklist</h1>
      <p className="muted">Any payment from a listed merchant, device or IP is blocked outright. Devices are added automatically when an analyst confirms fraud.</p>
      {admin && (
        <form className="card inline-form" onSubmit={add}>
          <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}><option>MERCHANT</option><option>DEVICE</option><option>IP</option></select>
          <input placeholder="Value, e.g. LuckyBet Casino" value={form.value} onChange={(e) => setForm({ ...form, value: e.target.value })} required />
          <input placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          <button className="btn">Add</button>
        </form>
      )}
      {msg && <div className="error">{msg}</div>}
      <div className="card">
        <table>
          <thead><tr><th>Type</th><th>Value</th><th>Reason</th><th>Added by</th><th>When</th>{admin && <th />}</tr></thead>
          <tbody>{items.map((b) => (
            <tr key={b.id}><td>{b.type}</td><td><code>{b.value}</code></td><td>{b.reason}</td><td>{b.addedBy}</td><td>{when(b.createdAt)}</td>
              {admin && <td><button className="btn ghost small" onClick={() => remove(b.id)}>Remove</button></td>}</tr>
          ))}</tbody>
        </table>
        {items.length === 0 && <p className="muted">The blocklist is empty.</p>}
      </div>
    </div>
  );
}
