const rateBuckets = new Map();
function allowed(req) {
  const ip = String(req.headers["x-forwarded-for"] || req.socket?.remoteAddress || "unknown").split(",")[0].trim();
  const now = Date.now(), b = rateBuckets.get(ip) || { start: now, count: 0 };
  if (now - b.start > 60_000) { b.start = now; b.count = 0; }
  b.count++; rateBuckets.set(ip, b);
  return b.count <= 8;
}
export default async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "POST") return res.status(405).json({ ok: false, error: "Method not allowed" });
  if (!allowed(req)) return res.status(429).json({ ok: false, error: "Upload limit reached. Try again later." });
  try {
    const token = process.env.GITHUB_TOKEN, owner = process.env.GITHUB_OWNER, repo = process.env.GITHUB_REPO;
    const branch = process.env.GITHUB_BRANCH || "main";
    if (!token || !owner || !repo) return res.status(500).json({ ok: false, error: "GitHub env vars missing on Vercel" });
    const { imageBase64, filename = "coin" } = req.body || {};
    if (typeof imageBase64 !== "string" || !imageBase64) return res.status(400).json({ ok: false, error: "Image data missing" });
    const match = imageBase64.match(/^data:image\/(png|jpeg|jpg|webp);base64,([A-Za-z0-9+/=]+)$/i);
    if (!match) return res.status(400).json({ ok: false, error: "Only PNG, JPG and WEBP images are supported" });
    const cleanB64 = match[2];
    if (cleanB64.length > 2_800_000) return res.status(413).json({ ok: false, error: "Image too large (max 2MB)" });
    const safeName = String(filename).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 24) || "coin";
    const ext = match[1].toLowerCase() === "jpeg" ? "jpg" : match[1].toLowerCase();
    const filePath = `coins/${Date.now()}-${Math.random().toString(36).slice(2, 7)}-${safeName}.${ext}`;
    const ghRes = await fetch(`https://api.github.com/repos/${owner}/${repo}/contents/${filePath}`, {
      method: "PUT",
      headers: { Authorization: `Bearer ${token}`, Accept: "application/vnd.github+json", "Content-Type": "application/json", "X-GitHub-Api-Version": "2022-11-28" },
      body: JSON.stringify({ message: `Upload coin logo: ${safeName}.${ext}`, content: cleanB64, branch })
    });
    const ghJson = await ghRes.json().catch(() => ({}));
    if (!ghRes.ok) return res.status(ghRes.status).json({ ok: false, error: ghJson?.message || "GitHub upload failed" });
    return res.status(200).json({ ok: true, url: `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/${filePath}` });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err?.message || "Upload error" });
  }
}
