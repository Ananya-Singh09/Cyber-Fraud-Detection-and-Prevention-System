import { NavLink, useNavigate } from "react-router-dom";
import { isStaff, useAuth } from "../auth";

export default function Layout({ children }) {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  const links = isStaff(user)
    ? [["/dashboard", "Dashboard"], ["/alerts", "Alerts"], ["/transactions", "Transactions"], ["/pay", "Test payment"],
       ["/rules", "Rules"], ["/blocklist", "Blocklist"], ...(user.role === "ADMIN" ? [["/audit", "Audit log"]] : [])]
    : [["/pay", "Make a payment"], ["/transactions", "My transactions"], ["/rules", "How we protect you"]];

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">🛡️ FraudShield</div>
        <nav>{links.map(([to, label]) => <NavLink key={to} to={to}>{label}</NavLink>)}</nav>
        <div className="me">
          <div className="me-name">{user.fullName}</div>
          <div className="me-role">{user.role.toLowerCase()} · {user.email}</div>
          <button className="btn ghost small" onClick={() => { logout(); nav("/login"); }}>Log out</button>
        </div>
      </aside>
      <main className="content">{children}</main>
    </div>
  );
}
