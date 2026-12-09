
export default async function handler(req, res) {
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });
  try {
    const { imageBase64, filename } = req.body || {};
    if (!imageBase64 || typeof imageBase64 !== "string") return res.status(400).json({ ok: false, error: "Missing imageBase64" });
    const match = imageBase64.match(/^data:image\/(png|jpeg|jpg|webp|gif);base64,([A-Za-z0-9+/=]+)$/i);
    if (!match) return res.status(400).json({ ok: false, error: "Invalid image format" });

    const ext = match[1].toLowerCase() === "jpeg" ? "jpg" : match[1].toLowerCase();
    const token = process.env.GITHUB_TOKEN;
    const owner = process.env.GITHUB_OWNER;
    const repo = process.env.GITHUB_REPO;
    const branch = process.env.GITHUB_BRANCH || "main";
    if (!token || !owner || !repo) return res.status(500).json({ ok: false, error: "GitHub env vars missing" });

    const safeName = String(filename || "coin").replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 24) || "coin";
    const filePath = `uploads/${Date.now()}-${safeName}.${ext}`;
    const ghRes = await fetch(`https://api.github.com/repos/${owner}/${repo}/contents/${filePath}`, {
      method: "PUT",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json", "User-Agent": "BabyTTC-App" },
      body: JSON.stringify({ message: `Upload coin image ${safeName}`, content: match[2], branch })
    });
    const ghData = await ghRes.json().catch(() => ({}));
    if (!ghRes.ok) return res.status(ghRes.status).json({ ok: false, error: ghData?.message || "GitHub upload failed" });

    return res.status(200).json({ ok: true, url: `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/${filePath}` });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err?.message || "Server error" });
  }
}
