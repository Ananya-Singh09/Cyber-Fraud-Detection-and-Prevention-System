import { ruleLabel } from "../format";

export const DecisionBadge = ({ value }) => <span className={`badge d-${value}`}>{value}</span>;
export const SeverityBadge = ({ value }) => <span className={`badge s-${value}`}>{value}</span>;

export function RiskBar({ score }) {
  const cls = score >= 70 ? "high" : score >= 40 ? "mid" : "low";
  return (
    <div className="riskbar" title={`Risk ${score}/100`}>
      <div className={`fill ${cls}`} style={{ width: `${Math.max(score, 3)}%` }} />
      <span>{score}</span>
    </div>
  );
}

export function RuleHits({ hits }) {
  if (!hits?.length) return <p className="muted small">No fraud signals.</p>;
  return (
    <ul className="hits">
      {hits.map((h, i) => (
        <li key={i}><span className="pts">+{h.points}</span><b>{ruleLabel(h.code)}</b> <span className="muted">{h.reason}</span></li>
      ))}
    </ul>
  );
}
