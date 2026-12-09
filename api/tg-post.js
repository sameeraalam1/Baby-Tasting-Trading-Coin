export default async function handler(req, res) {
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });

  try {
    const token = process.env.TG_BOT_TOKEN;
    const chatId = process.env.TG_CHANNEL_USERNAME;
    if (!token || !chatId) {
      return res.status(500).json({ ok: false, error: "Telegram env vars missing" });
    }

    const { caption, imageUrl, replyMarkup } = req.body || {};
    if (!caption) return res.status(400).json({ ok: false, error: "Missing caption" });

    if (imageUrl && /^https:\/\/[^\s]+$/i.test(imageUrl)) {
      const photoRes = await fetch(`https://api.telegram.org/bot${token}/sendPhoto`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          chat_id: chatId,
          photo: imageUrl,
          caption,
          parse_mode: "HTML",
          reply_markup: replyMarkup || undefined
        })
      });
      const photoJson = await photoRes.json().catch(() => ({}));
      if (photoRes.ok && photoJson.ok) return res.status(200).json({ ok: true });
    }

    const msgRes = await fetch(`https://api.telegram.org/bot${token}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        chat_id: chatId,
        text: caption,
        parse_mode: "HTML",
        disable_web_page_preview: false,
        reply_markup: replyMarkup || undefined
      })
    });
    const msgJson = await msgRes.json().catch(() => ({}));
    if (!msgRes.ok || !msgJson.ok) {
      return res.status(500).json({ ok: false, error: msgJson?.description || "Telegram post failed" });
    }
    return res.status(200).json({ ok: true });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err?.message || "Server error" });
  }
}
