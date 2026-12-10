function setCors(res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
}

module.exports = async function handler(req, res) {
  setCors(res);
  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "POST") {
    return res.status(405).json({ ok: false, error: "Method not allowed" });
  }

  const botToken = process.env.TG_BOT_TOKEN;
  const chatId = process.env.TG_CHANNEL_ID || "@BabyTastingTradingCoin";
  if (!botToken) {
    return res.status(500).json({
      ok: false,
      error: "Missing TG_BOT_TOKEN in Vercel Environment Variables"
    });
  }

  try {
    const body = typeof req.body === "string" ? JSON.parse(req.body || "{}") : (req.body || {});
    const caption = String(body.caption || "").trim();
    const imageUrl = String(body.imageUrl || "").trim();
    const replyMarkup = body.replyMarkup || undefined;

    if (!caption) {
      return res.status(400).json({ ok: false, error: "Missing caption" });
    }

    const baseTg = `https://api.telegram.org/bot${botToken}`;
    const isHttpsImg = /^https:\/\//i.test(imageUrl);

    if (isHttpsImg) {
      const photoPayload = {
        chat_id: chatId,
        photo: imageUrl,
        caption: caption.slice(0, 1020),
        parse_mode: "HTML"
      };
      if (replyMarkup) photoPayload.reply_markup = replyMarkup;

      const photoResp = await fetch(`${baseTg}/sendPhoto`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(photoPayload)
      });
      const photoJson = await photoResp.json().catch(() => ({}));
      if (photoResp.ok && photoJson.ok) {
        return res.status(200).json({ ok: true, mode: "photo", messageId: photoJson.result?.message_id });
      }
    }

    const msgPayload = {
      chat_id: chatId,
      text: caption.slice(0, 4090),
      parse_mode: "HTML",
      disable_web_page_preview: false
    };
    if (replyMarkup) msgPayload.reply_markup = replyMarkup;

    const msgResp = await fetch(`${baseTg}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(msgPayload)
    });
    const msgJson = await msgResp.json().catch(() => ({}));
    if (!msgResp.ok || !msgJson.ok) {
      return res.status(502).json({
        ok: false,
        error: msgJson.description || "Telegram Bot API rejected message"
      });
    }

    return res.status(200).json({ ok: true, mode: "text", messageId: msgJson.result?.message_id });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err.message || "Telegram post error" });
  }
};
