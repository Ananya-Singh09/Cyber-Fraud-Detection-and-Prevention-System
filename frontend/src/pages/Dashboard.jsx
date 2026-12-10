import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { api } from "../api";
import { useAuth } from "../auth";
import { DecisionBadge, RiskBar } from "../components/Badges";
import { ruleLabel, rupees, when } from "../format";

const COLORS = { approved: "#22c55e", review: "#f59e0b", blocked: "#ef4444" };

export default function Dashboard() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [sim, setSim] = useState("");

  const load = () => api("/dashboard/summary?days=14").then(setData).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  const simulate = async () => {
    setSim("Generating…");
    try {
      const r = await api("/simulate?count=25", { method: "POST" });
      setSim(`${r.created} new transactions, ${r.flagged} flagged`);
      load();
    } catch (e) { setSim(e.message); }
  };

  if (error) return <div className="error">{error}</div>;
  if (!data) return <div className="muted">Loading dashboard…</div>;

  const daily = data.daily.map((d) => ({ ...d, day: d.date.slice(5) }));
  const maxRule = Math.max(1, ...data.topRules.map((r) => r.count));

  return (
    <div>
      <div className="page-head">
        <div><h1>Fraud overview</h1><p className="muted">Last 14 days · all customers</p></div>
        {user.role === "ADMIN" && (
          <div className="right"><button className="btn" onClick={simulate}>Simulate live traffic</button><div className="small muted">{sim}</div></div>
        )}
      </div>

      <div className="kpis">
        <div className="kpi"><span>Transactions</span><b>{data.transactions.toLocaleString("en-IN")}</b><small>{rupees(data.totalAmount)} processed</small></div>
        <div className="kpi"><span>Blocked</span><b className="red">{data.blocked}</b><small>{data.blockRatePct}% block rate</small></div>
        <div className="kpi"><span>Held for review</span><b className="amber">{data.review}</b><small>{data.approved} approved</small></div>
        <div className="kpi"><span>Fraud prevented</span><b className="green">{rupees(data.blockedAmount)}</b><small>value of blocked payments</small></div>
        <Link to="/alerts" className="kpi link"><span>Open alerts</span><b>{data.openAlerts}</b><small>waiting for an analyst →</small></Link>
      </div>

      <div className="grid2">
        <div className="card">
          <h3>Decisions per day</h3>
          <ResponsiveContainer width="100%" height={260}>
            <BarChart data={daily}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1f2a44" />
              <XAxis dataKey="day" stroke="#8b97b5" fontSize={12} />
              <YAxis stroke="#8b97b5" fontSize={12} allowDecimals={false} />
              <Tooltip contentStyle={{ background: "#0f172a", border: "1px solid #1f2a44" }} />
              <Legend />
              <Bar dataKey="approved" stackId="a" fill={COLORS.approved} />
              <Bar dataKey="review" stackId="a" fill={COLORS.review} />
              <Bar dataKey="blocked" stackId="a" fill={COLORS.blocked} />
            </BarChart>
          </ResponsiveContainer>
        </div>
        <div className="card">
          <h3>Most frequent fraud signals</h3>
          {data.topRules.length === 0 ? <p className="muted">No signals yet.</p> : data.topRules.map((r) => (
            <div key={r.code} className="hbar">
              <span>{ruleLabel(r.code)}</span>
              <div><i style={{ width: `${(100 * r.count) / maxRule}%` }} /></div>
              <b>{r.count}</b>
            </div>
          ))}
        </div>
      </div>

      <div className="card">
        <h3>Latest flagged payments</h3>
        <table>
          <thead><tr><th>When</th><th>Customer</th><th>Amount</th><th>Merchant</th><th>Where</th><th>Risk</th><th>Decision</th></tr></thead>
          <tbody>{data.latestFlagged.map((t) => (
            <tr key={t.id}><td>{when(t.createdAt)}</td><td>{t.customer}</td><td>{rupees(t.amount)}</td><td>{t.merchant}</td>
              <td>{t.city}, {t.country}</td><td><RiskBar score={t.riskScore} /></td><td><DecisionBadge value={t.decision} /></td></tr>
          ))}</tbody>
        </table>
      </div>
    </div>
  );
}
