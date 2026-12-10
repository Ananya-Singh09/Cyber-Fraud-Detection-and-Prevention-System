import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { homeFor, useAuth } from "../auth";

const DEMO = [
  ["Admin", "admin@cyberfraud.demo", "Admin@123", "Everything incl. blocklist, audit log, traffic simulator"],
  ["Fraud analyst", "analyst@cyberfraud.demo", "Analyst@123", "Dashboard and alert review queue"],
  ["Customer", "riya@cyberfraud.demo", "Customer@123", "Make payments and see how they're scored"],
];

export default function Login() {
  const { user, signIn } = useAuth();
  const nav = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  if (user) return <Navigate to={homeFor(user)} replace />;

  const submit = async (e, creds) => {
    e?.preventDefault();
    setBusy(true); setError("");
    try {
      const u = await signIn("/auth/login", creds || { email, password });
      nav(homeFor(u));
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  };

  return (
    <div className="auth-page">
      <div className="auth-hero">
        <h1>🛡️ FraudShield</h1>
        <p>Real-time fraud detection for digital payments. Every transaction is scored by a rule-based risk engine,
          approved, held for review or blocked in milliseconds, and suspicious ones land in an analyst's queue.</p>
        <ul className="ticks">
          <li>9 fraud signals: impossible travel, card testing, velocity, new device, spending spikes…</li>
          <li>JWT authentication with role-based access (customer, analyst, admin)</li>
          <li>Analyst decisions feed the blocklist automatically</li>
        </ul>
      </div>
      <div className="card auth-card">
        <h2>Sign in</h2>
        <form onSubmit={submit}>
          <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
          <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required /></label>
          {error && <div className="error">{error}</div>}
          <button className="btn" disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
        </form>
        <p className="small muted">New customer? <Link to="/register">Create an account</Link></p>
        <div className="demo">
          <div className="small muted">Demo accounts (synthetic data) - one click to sign in:</div>
          {DEMO.map(([role, em, pw, what]) => (
            <button key={em} className="demo-btn" disabled={busy} onClick={() => submit(null, { email: em, password: pw })}>
              <b>{role}</b><span>{em}</span><small>{what}</small>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
