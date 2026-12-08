
export default async function handler(req, res) {
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });
  try {
    const botToken = process.env.TG_BOT_TOKEN;
    const chatId = process.env.TG_CHANNEL_USERNAME || "@BabyTastingTradingCoin";
    if (!botToken) return res.status(500).json({ ok: false, error: "TG_BOT_TOKEN missing on Vercel" });

    const { caption = "", imageUrl = "", replyMarkup } = req.body || {};
    if (!caption) return res.status(400).json({ ok: false, error: "Caption required" });

    if (typeof imageUrl === "string" && /^https:\/\/[^\s]+$/i.test(imageUrl.trim())) {
      const safeCap = caption.length > 980 ? caption.slice(0, 977) + "..." : caption;
      const pRes = await fetch(`https://api.telegram.org/bot${botToken}/sendPhoto`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          chat_id: chatId,
          photo: imageUrl.trim(),
          caption: safeCap,
          parse_mode: "HTML",
          reply_markup: replyMarkup
        })
      });
      const pJson = await pRes.json().catch(() => ({}));
      if (pJson?.ok) return res.status(200).json({ ok: true });
    }

    const mRes = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        chat_id: chatId,
        text: caption,
        parse_mode: "HTML",
        reply_markup: replyMarkup,
        disable_web_page_preview: false
      })
    });
    const mJson = await mRes.json().catch(() => ({}));
    return res.status(mJson?.ok ? 200 : 400).json({ ok: Boolean(mJson?.ok), error: mJson?.description || "" });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err?.message || "Telegram post error" });
  }
}
