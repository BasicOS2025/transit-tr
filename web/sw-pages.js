const prefix='transit-pages-',CORE=prefix+'2.4.0-core-live5',VERIFIED='transit-verified-packs-v1';
const files=['./','./index.html','./style.css','./live-app.js','./pages-mode.js','./pages-api.js','./smart-tools.js','./offline-bootstrap.js','./first-run.js','./privacy.txt','./terms.txt','./map.js','./journey.js','./journey-core.js','./places.js','./favicon.webp','./icon-192.png','./fonts/Geist-Regular.ttf','./pages-data/cities.json','./pages-data/rail-networks.json','./pages-data/rail-estimates.json'];
self.addEventListener('install',e=>e.waitUntil(caches.open(CORE).then(c=>c.addAll(files)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith(prefix)&&k!==CORE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{const u=new URL(e.request.url),scope=new URL(self.registration.scope);if(e.request.method!=='GET'||u.origin!==scope.origin||!u.pathname.startsWith(scope.pathname))return;
 if(/\/pages-data\/catalog-\d+\.gz$/.test(u.pathname)){e.respondWith(fetch(e.request).catch(async()=>await(await caches.open(VERIFIED)).match(e.request)||Response.error()));return;}
 e.respondWith(fetch(e.request).catch(async()=>await(await caches.open(CORE)).match(e.request)||Response.error()));
});
