import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api } from "../api";
import { useAuth } from "../auth";

export default function Register() {
  const { signIn } = useAuth();
  const nav = useNavigate();
  const [form, setForm] = useState({ fullName: "", email: "", password: "", homeCity: "Delhi" });
  const [cities, setCities] = useState(["Delhi"]);
  const [error, setError] = useState("");
  useEffect(() => { api("/cities").then((c) => setCities(c.slice(0, 10))).catch(() => {}); }, []);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault(); setError("");
    try { await signIn("/auth/register", form); nav("/pay"); } catch (err) { setError(err.message); }
  };

  return (
    <div className="auth-page single">
      <div className="card auth-card">
        <h2>Create a customer account</h2>
        <form onSubmit={submit}>
          <label>Full name<input value={form.fullName} onChange={set("fullName")} required /></label>
          <label>Email<input type="email" value={form.email} onChange={set("email")} required /></label>
          <label>Password (8+ characters)<input type="password" minLength={8} value={form.password} onChange={set("password")} required /></label>
          <label>Home city<select value={form.homeCity} onChange={set("homeCity")}>{cities.map((c) => <option key={c}>{c}</option>)}</select></label>
          {error && <div className="error">{error}</div>}
          <button className="btn">Create account</button>
        </form>
        <p className="small muted">Already registered? <Link to="/login">Sign in</Link></p>
      </div>
    </div>
  );
}
