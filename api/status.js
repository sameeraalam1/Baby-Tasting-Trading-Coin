export default async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "GET") return res.status(405).json({ ok: false, error: "Method not allowed" });
  const required = ["TG_BOT_TOKEN", "TG_CHANNEL_USERNAME", "CRON_SECRET", "FIREBASE_DATABASE_URL"];
  const configured = Object.fromEntries(required.map((key) => [key, Boolean(process.env[key])]));
  const missing = required.filter((key) => !configured[key]);
  return res.status(missing.length ? 503 : 200).json({
    ok: missing.length === 0,
    service: "Baby Tasting Trading Coin API",
    telegramLaunchPosting: configured.TG_BOT_TOKEN && configured.TG_CHANNEL_USERNAME,
    dailySpotlight: configured.CRON_SECRET && configured.FIREBASE_DATABASE_URL,
    missing
  });
}
