const inr = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });
export const rupees = (n) => inr.format(Number(n || 0));
export const when = (iso) =>
  new Date(iso).toLocaleString("en-IN", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" });
export const ruleLabel = (code) => code.replaceAll("_", " ").toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
