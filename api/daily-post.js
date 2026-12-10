function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, ch => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[ch]));
}
export default async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "GET") return res.status(405).json({ ok: false, error: "Method not allowed" });
  const secret = process.env.CRON_SECRET;
  if (!secret || req.headers.authorization !== `Bearer ${secret}`) return res.status(401).json({ ok: false, error: "Unauthorized" });
  const botToken = process.env.TG_BOT_TOKEN;
  const chatId = process.env.TG_CHANNEL_USERNAME;
  const dbUrl = (process.env.FIREBASE_DATABASE_URL || "").replace(/\/$/, "");
  if (!botToken || !chatId || !dbUrl) return res.status(500).json({ ok: false, error: "Missing TG_BOT_TOKEN, TG_CHANNEL_USERNAME or FIREBASE_DATABASE_URL" });
  try {
    const dbRes = await fetch(`${dbUrl}/launchedCoins.json`, { headers: { Accept: "application/json" }, signal: AbortSignal.timeout(10000) });
    if (!dbRes.ok) throw new Error(`Firebase read failed (${dbRes.status}); allow authenticated server read or configure database access`);
    const data = await dbRes.json();
    const coins = Object.values(data || {}).filter(c => c && c.tokenAddress && c.name && c.symbol);
    if (!coins.length) return res.status(200).json({ ok: true, skipped: true, reason: "No launched coins" });
    coins.sort((a,b) => Number(a.createdAt || 0) - Number(b.createdAt || 0));
    const day = Math.floor(Date.now() / 86400000);
    const coin = coins[day % coins.length];
    const ca = escapeHtml(coin.tokenAddress);
    const coinUrl = /^https:\/\//i.test(String(coin.coinLink || "")) ? String(coin.coinLink) : `https://tonviewer.com/${encodeURIComponent(coin.tokenAddress)}`;
    const caption = `🌟 <b>Daily Coin Spotlight</b>\n\n🪙 <b>${escapeHtml(coin.name)} ($${escapeHtml(coin.symbol)})</b>\n${escapeHtml(String(coin.description || "" ).slice(0, 350))}\n\n📄 CA: <code>${ca}</code>\n\n🔗 ${escapeHtml(coinUrl)}`;
    const tgRes = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ chat_id: chatId, text: caption, parse_mode: "HTML", disable_web_page_preview: false }),
      signal: AbortSignal.timeout(10000)
    });
    const result = await tgRes.json().catch(() => ({}));
    if (!tgRes.ok || !result.ok) return res.status(502).json({ ok: false, error: result.description || "Telegram publish failed" });
    return res.status(200).json({ ok: true, coin: `${coin.name} (${coin.symbol})` });
  } catch (error) {
    return res.status(500).json({ ok: false, error: error.message || "Daily post failed" });
  }
}
