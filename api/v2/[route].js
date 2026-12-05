const UPSTREAM = 'https://transit-b0b5ychfz-orxan-ai.vercel.app';
const ALLOWED_ROUTE = /^[a-z][a-z0-9-]{0,40}$/;
const FORWARDED_HEADERS = ['content-type', 'cache-control', 'x-content-type-options'];

async function readBody(request) {
  const chunks = [];
  for await (const chunk of request) chunks.push(Buffer.from(chunk));
  return Buffer.concat(chunks);
}

export default async function handler(request, response) {
  const method = String(request.method || 'GET').toUpperCase();
  if (!['GET', 'POST'].includes(method)) {
    response.setHeader('Allow', 'GET, POST');
    response.status(405).json({ message: 'Yöntem desteklenmiyor' });
    return;
  }

  const incoming = new URL(request.url || '/', 'https://transit.invalid');
  const match = incoming.pathname.match(/^\/api\/v2\/([^/]+)$/);
  const bypass = process.env.VERCEL_AUTOMATION_BYPASS_SECRET;
  if (!match || !ALLOWED_ROUTE.test(match[1]) || !bypass) {
    response.status(404).json({ message: 'Servis bulunamadı' });
    return;
  }

  const upstream = new URL(`/api/v2/${match[1]}`, UPSTREAM);
  upstream.search = incoming.search;
  const headers = { accept: request.headers.accept || 'application/json', 'x-vercel-protection-bypass': bypass };
  if (request.headers['content-type']) headers['content-type'] = request.headers['content-type'];

  try {
    const body = method === 'POST' ? await readBody(request) : undefined;
    const result = await fetch(upstream, { method, headers, body, redirect: 'manual' });
    for (const name of FORWARDED_HEADERS) {
      const value = result.headers.get(name);
      if (value) response.setHeader(name, value);
    }
    const data = Buffer.from(await result.arrayBuffer());
    response.status(result.status).send(data);
  } catch {
    response.status(502).json({ message: 'Ulaşım API’sine şu anda erişilemiyor' });
  }
}
