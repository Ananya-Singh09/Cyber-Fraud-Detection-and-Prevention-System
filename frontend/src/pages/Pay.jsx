import { useEffect, useState } from "react";
import { api } from "../api";
import { useAuth } from "../auth";
import { DecisionBadge, RiskBar, RuleHits } from "../components/Badges";
import { rupees } from "../format";

const MERCHANTS = [
  ["Zomato", "FOOD"], ["BigBasket", "GROCERY"], ["Amazon India", "SHOPPING"], ["Croma", "ELECTRONICS"],
  ["IRCTC", "TRAVEL"], ["Indian Oil", "FUEL"], ["CoinFlash Exchange", "CRYPTO"], ["GiftHub Dubai", "GIFT_CARDS"],
  ["LuckyBet Casino", "GAMBLING"], ["Harrods London", "SHOPPING"],
];
const COUNTRY = { London: "GB", Dubai: "AE", Singapore: "SG", Lagos: "NG" };
const SCENARIOS = [
  ["Normal food order", { merchant: 0, amount: 450, device: "phone", city: "home" }],
  ["Big purchase on a new device", { merchant: 3, amount: 65000, device: "new", city: "home" }],
  ["Card used in London", { merchant: 9, amount: 42000, device: "new", city: "London" }],
  ["Crypto buy, new device", { merchant: 6, amount: 95000, device: "new", city: "home" }],
];

export default function Pay() {
  const { user } = useAuth();
  const [cities, setCities] = useState([]);
  const [merchant, setMerchant] = useState(0);
  const [amount, setAmount] = useState(450);
  const [channel, setChannel] = useState("UPI");
  const [device, setDevice] = useState("phone");
  const [city, setCity] = useState(user.homeCity || "Delhi");
  const [newDeviceId] = useState(() => "dev-" + Math.random().toString(16).slice(2, 8));
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => { api("/cities").then(setCities).catch(() => {}); }, []);
  const deviceId = device === "new" ? newDeviceId : `dev-${user.id}-${device}`;

  const applyScenario = (s) => {
    setMerchant(s.merchant); setAmount(s.amount); setDevice(s.device);
    setCity(s.city === "home" ? user.homeCity || "Delhi" : s.city);
    setChannel(s.merchant === 9 ? "CARD" : "UPI");
  };

  const pay = async (e) => {
    e.preventDefault(); setBusy(true); setError(""); setResult(null);
    const [name, category] = MERCHANTS[merchant];
    try {
      setResult(await api("/transactions", { method: "POST", body: {
        amount: Number(amount), merchant: name, merchantCategory: category, channel, deviceId,
        country: COUNTRY[city] || "IN", city,
      }}));
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  };

  return (
    <div>
      <h1>Make a payment</h1>
      <p className="muted">Every payment is scored by the fraud engine before it goes through. Try a scenario to see each rule fire.</p>
      <div className="scenarios">{SCENARIOS.map(([label, s]) => <button key={label} className="chip" onClick={() => applyScenario(s)}>{label}</button>)}</div>
      <div className="grid2">
        <form className="card" onSubmit={pay}>
          <label>Merchant<select value={merchant} onChange={(e) => setMerchant(Number(e.target.value))}>
            {MERCHANTS.map(([n, c], i) => <option key={n} value={i}>{n} · {c.toLowerCase().replace("_", " ")}</option>)}</select></label>
          <label>Amount (₹)<input type="number" min="1" step="1" value={amount} onChange={(e) => setAmount(e.target.value)} required /></label>
          <div className="row2">
            <label>Method<select value={channel} onChange={(e) => setChannel(e.target.value)}>
              {["UPI", "CARD", "NETBANKING", "WALLET"].map((c) => <option key={c}>{c}</option>)}</select></label>
            <label>Device<select value={device} onChange={(e) => setDevice(e.target.value)}>
              <option value="phone">My phone</option><option value="laptop">My laptop</option><option value="new">A new device</option></select></label>
          </div>
          <label>Paying from<select value={city} onChange={(e) => setCity(e.target.value)}>
            {cities.map((c) => <option key={c} value={c}>{c}{COUNTRY[c] ? ` (${COUNTRY[c]})` : ""}{c === user.homeCity ? " - home" : ""}</option>)}</select></label>
          {error && <div className="error">{error}</div>}
          <button className="btn" disabled={busy}>{busy ? "Scoring…" : `Pay ${rupees(amount)}`}</button>
        </form>
        <div className="card">
          {!result ? <p className="muted">The fraud engine's decision will appear here.</p> : (
            <div className={`result r-${result.decision}`}>
              <div className="result-head">
                <DecisionBadge value={result.decision} />
                <span className="big">{rupees(result.amount)} at {result.merchant}</span>
              </div>
              <p>{result.decision === "APPROVED" ? "Payment approved." : result.decision === "REVIEW"
                ? "Payment held: a fraud analyst will review it." : "Payment blocked to protect your account."}</p>
              <div className="small muted">Risk score</div>
              <RiskBar score={result.riskScore} />
              <h3>Why</h3>
              <RuleHits hits={result.ruleHits} />
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
