// Enabled only in the generated GitHub Pages build.
export const pagesMode=typeof document!=='undefined'&&document.querySelector('meta[name="transit-host"]')?.content==='github-pages';
export const staticURL=(name,base=globalThis.location.href)=>new URL('./pages-data/'+name,base);
export function packURL(city){return pagesMode?staticURL('catalog-'+Number(city)+'.gz').href:'/api/v2/offline?city='+Number(city);}
export function manifestURL(city){return pagesMode?staticURL('manifest-'+Number(city)+'.json').href:'/api/v2/offline-manifest?city='+Number(city);}
