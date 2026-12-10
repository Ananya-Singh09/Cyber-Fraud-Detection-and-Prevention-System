import { Fragment, useEffect, useState } from "react";
import { api } from "../api";
import { isStaff, useAuth } from "../auth";
import { DecisionBadge, RiskBar, RuleHits } from "../components/Badges";
import { rupees, when } from "../format";

export default function Transactions() {
  const { user } = useAuth();
  const staff = isStaff(user);
  const [filter, setFilter] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [open, setOpen] = useState(null);

  useEffect(() => {
    const q = new URLSearchParams({ page, size: 25, ...(filter ? { decision: filter } : {}) });
    api(`/transactions?${q}`).then(setData).catch(() => setData({ items: [], total: 0 }));
  }, [filter, page]);

  const pages = data ? Math.ceil(data.total / 25) : 0;
  return (
    <div>
      <div className="page-head">
        <h1>{staff ? "All transactions" : "My transactions"}</h1>
        {staff && (
          <select value={filter} onChange={(e) => { setFilter(e.target.value); setPage(0); }}>
            <option value="">All decisions</option><option>APPROVED</option><option>REVIEW</option><option>BLOCKED</option>
          </select>
        )}
      </div>
      <div className="card">
        {!data ? <p className="muted">Loading…</p> : data.items.length === 0 ? <p className="muted">No transactions yet.</p> : (
          <table>
            <thead><tr><th>When</th>{staff && <th>Customer</th>}<th>Amount</th><th>Merchant</th><th>Method</th><th>Where</th><th>Risk</th><th>Decision</th></tr></thead>
            <tbody>{data.items.map((t) => (
              <Fragment key={t.id}>
                <tr className="clickable" onClick={() => setOpen(open === t.id ? null : t.id)}>
                  <td>{when(t.createdAt)}</td>{staff && <td>{t.customer}</td>}<td>{rupees(t.amount)}</td><td>{t.merchant}</td>
                  <td>{t.channel}</td><td>{t.city}, {t.country}</td><td><RiskBar score={t.riskScore} /></td><td><DecisionBadge value={t.decision} /></td>
                </tr>
                {open === t.id && <tr className="detail"><td colSpan={staff ? 8 : 7}>
                  <div className="small muted">#{t.id} · device {t.deviceId} · {t.merchantCategory}</div><RuleHits hits={t.ruleHits} />
                </td></tr>}
              </Fragment>
            ))}</tbody>
          </table>
        )}
        {pages > 1 && (
          <div className="pager">
            <button className="btn ghost small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Newer</button>
            <span className="small muted">Page {page + 1} of {pages}</span>
            <button className="btn ghost small" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>Older →</button>
          </div>
        )}
      </div>
    </div>
  );
}
