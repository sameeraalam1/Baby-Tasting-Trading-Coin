module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") return res.status(200).end();
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });

  try {
    const token = process.env.GITHUB_TOKEN;
    const owner = process.env.GITHUB_OWNER;
    const repo = process.env.GITHUB_REPO;
    const branch = process.env.GITHUB_BRANCH || "main";
    if (!token || !owner || !repo) {
      return res.status(500).json({ ok: false, error: "Set GITHUB_TOKEN, GITHUB_OWNER, GITHUB_REPO on Vercel" });
    }

    const body = typeof req.body === "string" ? JSON.parse(req.body) : (req.body || {});
    const { imageBase64, filename = "coin.jpg" } = body;
    if (!imageBase64 || typeof imageBase64 !== "string") {
      return res.status(400).json({ ok: false, error: "Image data missing" });
    }

    const match = imageBase64.match(/^data:image\/(png|jpeg|jpg|webp|gif);base64,(.+)$/i);
    const ext = match ? (match[1].toLowerCase() === "jpeg" ? "jpg" : match[1].toLowerCase()) : "jpg";
    const cleanB64 = match ? match[2] : imageBase64;
    if (cleanB64.length > 2800000) {
      return res.status(413).json({ ok: false, error: "Image too large (max 2MB)" });
    }

    const safeName = String(filename).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 24) || "coin";
    const filePath = `coins/${Date.now()}-${Math.random().toString(36).slice(2, 7)}-${safeName}.${ext}`;

    const ghRes = await fetch(`https://api.github.com/repos/${owner}/${repo}/contents/${filePath}`, {
      method: "PUT",
      headers: {
        Authorization: `Bearer ${token}`,
        Accept: "application/vnd.github+json",
        "Content-Type": "application/json",
        "User-Agent": "BabyTTC-Uploader",
        "X-GitHub-Api-Version": "2022-11-28"
      },
      body: JSON.stringify({
        message: `Upload coin logo: ${safeName}.${ext}`,
        content: cleanB64,
        branch
      })
    });

    const ghJson = await ghRes.json().catch(() => ({}));
    if (!ghRes.ok) {
      return res.status(ghRes.status).json({ ok: false, error: ghJson.message || "GitHub upload failed" });
    }

    const rawUrl = `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/${filePath}`;
    return res.status(200).json({ ok: true, url: rawUrl });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err && err.message ? err.message : "Upload error" });
  }
};
