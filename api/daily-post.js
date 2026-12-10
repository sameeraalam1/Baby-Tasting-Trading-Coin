const FIREBASE_RTDB_URL = "https://babytastingtradingcoinbot-default-rtdb.firebaseio.com";
const BOT_LINK = "https://t.me/BabyTastingTradingCoinBot";

module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  const botToken = process.env.TG_BOT_TOKEN;
  const chatId = process.env.TG_CHANNEL_ID || "@BabyTastingTradingCoin";

  if (!botToken) {
    return res.status(200).json({
      ok: false,
      skipped: true,
      reason: "TG_BOT_TOKEN not set in Vercel Environment Variables"
    });
  }

  try {
    const fbResp = await fetch(`${FIREBASE_RTDB_URL}/launchedCoins.json`);
    const fbData = await fbResp.json().catch(() => ({}));
    const coins = Object.values(fbData || {}).filter((c) => c && c.symbol && c.name);
    coins.sort((a, b) => (Number(b.vol24h || 0) - Number(a.vol24h || 0)) || (Number(b.createdAt || 0) - Number(a.createdAt || 0)));

    const topList = coins.slice(0, 5);
    const lines = topList.map((c, idx) => {
      const p = Number(c.priceUsd || 0);
      const priceTxt = p > 0 ? `$${p < 0.01 ? p.toFixed(6) : p.toFixed(4)}` : "New Launch";
      return `${idx + 1}. <b>${c.name} ($${c.symbol})</b> — ${priceTxt}`;
    });

    const caption = [
      "📊 <b>Daily TON Market Pulse • BTC Mini App</b>",
      "",
      lines.length ? lines.join("\n") : "Launch your TON coin with 0% trading tax & instant 1-click Buy/Sell!",
      "",
      `⚡ Open Mini App: ${BOT_LINK}`
    ].join("\n");

    const tgResp = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        chat_id: chatId,
        text: caption,
        parse_mode: "HTML",
        reply_markup: {
          inline_keyboard: [[{ text: "🚀 Open Mini App", url: BOT_LINK }]]
        }
      })
    });
    const tgJson = await tgResp.json().catch(() => ({}));
    return res.status(200).json({ ok: Boolean(tgJson.ok), count: coins.length });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err.message || "Daily post failed" });
  }
};
