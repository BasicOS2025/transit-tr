# Transit TR public API deployment

- Deploy this branch as a separate Vercel project, with the repository root as Root Directory. Use the Hobby plan only if the project meets its personal/non-commercial terms.
- Before public access, configure Firewall > Configure > New Rule: Request Path starts with /api/ ; Rate Limit; Fixed Window; 60 seconds; 10 requests; IP counting key only; action 429; publish the rule. Vercel tracks counters per region. This is NOT a strict global limit; if that is required, a shared atomic counter store is needed. Do not replace it with an unbounded process-local map.
- Validate the rule by sending 11 GET /api/v2/health requests from the same IP in one window; the eleventh should be 429 for the same region. Avoid abuse or testing against upstream providers.
- Client access is keyless. Never send provider keys, credentials, tokens or upstream raw errors to API clients. Do not expose /sync or arbitrary upstream proxies.
- This branch currently exposes health only. The data endpoints deliberately return 503 until review of provider access and redistribution rights is completed. Run python3 tools/legal_release_check.py and review legal/README.md before enabling any data routes. Do not mark approvals without evidence.
- Host the static docs independently via GitHub Pages (select the api/public-v2 branch and publish an artifact containing docs/public-api/index.html via Actions). No transit datasets or credentials should be in the published artifact.
- Vercel quotas apply; availability and zero-cost operation are not guaranteed. See https://vercel.com/docs/vercel-firewall/vercel-waf/rate-limiting and https://vercel.com/docs/plans/hobby.
