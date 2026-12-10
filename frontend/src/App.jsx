import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import { homeFor, isStaff, useAuth } from "./auth";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import Pay from "./pages/Pay";
import Transactions from "./pages/Transactions";
import Alerts from "./pages/Alerts";
import Rules from "./pages/Rules";
import Blocklist from "./pages/Blocklist";
import Audit from "./pages/Audit";

function Guard({ children, staff, admin }) {
  const { user, ready } = useAuth();
  if (!ready) return <div className="center muted">Loading…</div>;
  if (!user) return <Navigate to="/login" replace />;
  if (staff && !isStaff(user)) return <Navigate to="/pay" replace />;
  if (admin && user.role !== "ADMIN") return <Navigate to="/dashboard" replace />;
  return <Layout>{children}</Layout>;
}

export default function App() {
  const { user, ready } = useAuth();
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/dashboard" element={<Guard staff><Dashboard /></Guard>} />
      <Route path="/alerts" element={<Guard staff><Alerts /></Guard>} />
      <Route path="/blocklist" element={<Guard staff><Blocklist /></Guard>} />
      <Route path="/audit" element={<Guard admin><Audit /></Guard>} />
      <Route path="/pay" element={<Guard><Pay /></Guard>} />
      <Route path="/transactions" element={<Guard><Transactions /></Guard>} />
      <Route path="/rules" element={<Guard><Rules /></Guard>} />
      <Route path="*" element={ready ? <Navigate to={user ? homeFor(user) : "/login"} replace /> : null} />
    </Routes>
  );
}
