const API_ORIGIN = process.env.JAVALIN_API_ORIGIN ?? "http://34.192.66.135:8080";
const EXCLUDED_REQUEST_HEADERS = new Set(["connection", "content-length", "host"]);
const EXCLUDED_RESPONSE_HEADERS = new Set(["connection", "content-encoding", "transfer-encoding"]);

export const config = { api: { bodyParser: false } };

export default async function handler(request, response) {
  const path = Array.isArray(request.query.path) ? request.query.path.join("/") : String(request.query.path ?? "");
  const query = new URLSearchParams();
  for (const [name, value] of Object.entries(request.query)) {
    if (name !== "path") for (const item of Array.isArray(value) ? value : [value]) query.append(name, String(item));
  }
  const targetUrl = new URL(`/api/${path}`, API_ORIGIN);
  targetUrl.search = query;
  const headers = new Headers();

  for (const [name, value] of Object.entries(request.headers)) {
    if (value && !EXCLUDED_REQUEST_HEADERS.has(name.toLowerCase())) headers.set(name, Array.isArray(value) ? value.join(", ") : value);
  }

  try {
    const upstream = await fetch(targetUrl, {
      method: request.method,
      headers,
      body: ["GET", "HEAD"].includes(request.method ?? "GET") ? undefined : request,
      duplex: "half"
    });
    for (const [name, value] of upstream.headers) {
      if (!EXCLUDED_RESPONSE_HEADERS.has(name.toLowerCase())) response.setHeader(name, value);
    }
    response.status(upstream.status).send(Buffer.from(await upstream.arrayBuffer()));
  } catch {
    response.status(502).json({ code: "API_NO_DISPONIBLE", message: "No fue posible conectar con el servidor de clases." });
  }
}
