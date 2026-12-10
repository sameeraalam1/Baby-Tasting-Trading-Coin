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

  try {
    const body = typeof req.body === "string" ? JSON.parse(req.body || "{}") : (req.body || {});
    const rawData = String(body.imageBase64 || "").trim();
    const rawName = String(body.filename || "coin.jpg").trim();

    if (!rawData) {
      return res.status(400).json({ ok: false, error: "Missing imageBase64" });
    }

    const match = rawData.match(/^data:image\/(png|jpeg|jpg|webp|gif);base64,(.+)$/i);
    const ext = (match ? match[1].toLowerCase().replace("jpeg", "jpg") : "jpg");
    const base64Clean = (match ? match[2] : rawData).replace(/\s+/g, "");

    if (!base64Clean || base64Clean.length > 5_600_000) {
      return res.status(400).json({ ok: false, error: "Image too large (max ~4MB)" });
    }

    const baseName = rawName
      .replace(/\.[^.]+$/, "")
      .toLowerCase()
      .replace(/[^a-z0-9_-]/g, "")
      .slice(0, 28) || "coin";
    const uniqueName = `${baseName}-${Date.now().toString(36)}.${ext}`;

    const githubToken = process.env.GITHUB_TOKEN;
    const githubRepo = process.env.GITHUB_REPO || "sameeraalam1/Baby-Tasting-Trading-Coin";
    const githubBranch = process.env.GITHUB_BRANCH || "main";

    if (githubToken) {
      const filePath = `coin-images/${uniqueName}`;
      const apiUrl = `https://api.github.com/repos/${githubRepo}/contents/${filePath}`;

      const ghResp = await fetch(apiUrl, {
        method: "PUT",
        headers: {
          "Authorization": `Bearer ${githubToken}`,
          "Accept": "application/vnd.github+json",
          "Content-Type": "application/json",
          "User-Agent": "BabyTastingTradingCoin-Vercel"
        },
        body: JSON.stringify({
          message: `Upload launch image ${uniqueName}`,
          content: base64Clean,
          branch: githubBranch
        })
      });

      const ghData = await ghResp.json().catch(() => ({}));
      if (!ghResp.ok) {
        return res.status(ghResp.status).json({
          ok: false,
          error: ghData.message || `GitHub upload failed (${ghResp.status})`
        });
      }

      const publicUrl = `https://raw.githubusercontent.com/${githubRepo}/${githubBranch}/${filePath}`;
      return res.status(200).json({ ok: true, url: publicUrl, provider: "github" });
    }

    const imgbbKey = process.env.IMGBB_API_KEY;
    if (imgbbKey) {
      const form = new URLSearchParams();
      form.append("key", imgbbKey);
      form.append("image", base64Clean);
      form.append("name", baseName);
      const ibResp = await fetch("https://api.imgbb.com/1/upload", {
        method: "POST",
        body: form
      });
      const ibData = await ibResp.json().catch(() => ({}));
      const url = ibData && ibData.data && (ibData.data.display_url || ibData.data.url);
      if (ibResp.ok && url) {
        return res.status(200).json({ ok: true, url, provider: "imgbb" });
      }
    }

    return res.status(500).json({
      ok: false,
      error: "Add GITHUB_TOKEN (or IMGBB_API_KEY) in Vercel Environment Variables to auto-generate image URLs"
    });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err.message || "Upload failed" });
  }
};
