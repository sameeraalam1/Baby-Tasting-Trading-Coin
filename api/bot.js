module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  if (req.method === "GET") {
    return res.status(200).json({ ok: true, endpoint: "Telegram Bot Webhook" });
  }
  if (req.method !== "POST") {
    return res.status(405).json({ ok: false, error: "Method not allowed" });
  }

  const botToken = process.env.TG_BOT_TOKEN;
  if (!botToken) {
    return res.status(500).json({ ok: false, error: "Missing TG_BOT_TOKEN" });
  }

  try {
    const update = typeof req.body === "string" ? JSON.parse(req.body || "{}") : (req.body || {});
    const msg = update.message || update.edited_message;
    const chatId = msg?.chat?.id;
    if (!chatId) return res.status(200).json({ ok: true, ignored: true });

    const host = req.headers["x-forwarded-host"] || req.headers.host || "babytastingtradingcoin.vercel.app";
    const miniAppUrl = process.env.MINI_APP_URL || `https://${host}`;

    const text = [
      "🚀 <b>Baby Tasting Trading Coin (BTC)</b>",
      "",
      "⚡ 1-Click Buy & Sell (0% Extra Tax)",
      "🎯 Market Price & Limit Orders",
      "🚀 Launch Mintable TON Coins + Auto Image URL"
    ].join("\n");

    await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        chat_id: chatId,
        text,
        parse_mode: "HTML",
        reply_markup: {
          inline_keyboard: [
            [{ text: "🚀 Open Trading Mini App", web_app: { url: miniAppUrl } }],
            [{ text: "📢 Join Channel", url: "https://t.me/BabyTastingTradingCoin" }]
          ]
        }
      })
    });

    return res.status(200).json({ ok: true });
  } catch (err) {
    return res.status(200).json({ ok: false, error: err.message });
  }
};
