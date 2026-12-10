module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.status(200).json({
    ok: true,
    app: "Baby Tasting Trading Coin",
    platform: "Telegram Mini Web App on Vercel",
    stack: {
      frontend: "HTML5 + CSS3 + Vanilla JavaScript (telegram-web-app.js, @tonconnect/ui, lightweight-charts)",
      backend: "Node.js 20 Serverless Functions (/api/*.js)"
    },
    swapFeeBps: 0,
    envStatus: {
      githubImageUploadConfigured: Boolean(process.env.GITHUB_TOKEN || process.env.IMGBB_API_KEY),
      telegramChannelPostConfigured: Boolean(process.env.TG_BOT_TOKEN)
    },
    timestamp: new Date().toISOString()
  });
};
