import { createContext, useContext, useEffect, useState } from "react";
import { api, getToken, setToken } from "./api";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    if (!getToken()) return setReady(true);
    api("/auth/me").then(setUser).catch(() => setToken(null)).finally(() => setReady(true));
  }, []);

  const signIn = async (path, body) => {
    const res = await api(path, { method: "POST", body });
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };
  const logout = () => { setToken(null); setUser(null); };

  return <AuthContext.Provider value={{ user, ready, signIn, logout }}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
export const isStaff = (user) => user && (user.role === "ANALYST" || user.role === "ADMIN");
export const homeFor = (user) => (isStaff(user) ? "/dashboard" : "/pay");
