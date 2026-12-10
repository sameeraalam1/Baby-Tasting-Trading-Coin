const rateBuckets = new Map();
function rateLimit(req) {
  const forwarded = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim();
  const ip = forwarded || req.socket?.remoteAddress || "unknown";
  const now = Date.now();
  const bucket = rateBuckets.get(ip) || { start: now, count: 0 };
  if (now - bucket.start > 60_000) { bucket.start = now; bucket.count = 0; }
  bucket.count += 1;
  rateBuckets.set(ip, bucket);
  if (rateBuckets.size > 2000) {
    for (const [key, value] of rateBuckets) if (now - value.start > 120_000) rateBuckets.delete(key);
  }
  return bucket.count <= 5;
}
function validReplyMarkup(markup) {
  if (!markup) return undefined;
  if (!Array.isArray(markup.inline_keyboard) || markup.inline_keyboard.length > 4) return undefined;
  const rows = markup.inline_keyboard.slice(0, 4).map(row =>
    Array.isArray(row) ? row.slice(0, 3).filter(b =>
      b && typeof b.text === "string" && b.text.length <= 48 &&
      typeof b.url === "string" && /^https:\/\//i.test(b.url)
    ).map(b => ({ text: b.text, url: b.url })) : []
  ).filter(row => row.length);
  return rows.length ? { inline_keyboard: rows } : undefined;
}
export default async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });
  if (!rateLimit(req)) return res.status(429).json({ ok: false, error: "Too many posts. Please wait one minute." });
  try {
    const botToken = process.env.TG_BOT_TOKEN;
    const chatId = process.env.TG_CHANNEL_USERNAME || "@BabyTastingTradingCoin";
    if (!botToken) return res.status(500).json({ ok: false, error: "TG_BOT_TOKEN missing on Vercel" });
    const body = req.body || {};
    const caption = typeof body.caption === "string" ? body.caption.trim() : "";
    const imageUrl = typeof body.imageUrl === "string" ? body.imageUrl.trim() : "";
    const replyMarkup = validReplyMarkup(body.replyMarkup);
    if (!caption) return res.status(400).json({ ok: false, error: "Caption required" });
    if (caption.length > 4000) return res.status(413).json({ ok: false, error: "Post text is too long" });

    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 10000);
    try {
      if (/^https:\/\/[^\s]+$/i.test(imageUrl) && imageUrl.length < 1800) {
        const safeCap = caption.length > 980 ? caption.slice(0, 977) + "..." : caption;
        const photoRes = await fetch(`https://api.telegram.org/bot${botToken}/sendPhoto`, {
          method: "POST", signal: controller.signal,
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ chat_id: chatId, photo: imageUrl, caption: safeCap, parse_mode: "HTML", reply_markup: replyMarkup })
        });
        const photoJson = await photoRes.json().catch(() => ({}));
        if (photoRes.ok && photoJson?.ok) return res.status(200).json({ ok: true, type: "photo" });
      }
      const messageRes = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
        method: "POST", signal: controller.signal,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ chat_id: chatId, text: caption, parse_mode: "HTML", reply_markup: replyMarkup, disable_web_page_preview: false })
      });
      const messageJson = await messageRes.json().catch(() => ({}));
      return res.status(messageRes.ok && messageJson?.ok ? 200 : 400).json({
        ok: Boolean(messageRes.ok && messageJson?.ok),
        error: messageJson?.description || "Telegram could not publish the post"
      });
    } finally { clearTimeout(timeout); }
  } catch (err) {
    return res.status(500).json({ ok: false, error: err?.name === "AbortError" ? "Telegram request timed out" : (err?.message || "Telegram post error") });
  }
}
