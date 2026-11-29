// Public API entry point. Vercel Firewall must enforce IP rate limits before this handler.
const supported=new Set(['health','cities','catalog','nearby','route','rail','stop-times','schedule','live','statuses','izban-times']);
const json=(res,status,data)=>{res.statusCode=status;res.setHeader('Content-Type','application/json; charset=utf-8');res.setHeader('Cache-Control','no-store');res.end(JSON.stringify(data));};
export default async function handler(req,res){
 res.setHeader('Access-Control-Allow-Origin','*');
 res.setHeader('Access-Control-Allow-Methods','GET, OPTIONS');
 res.setHeader('X-Content-Type-Options','nosniff');
 const u=new URL(req.url,'https://transit-tr.invalid');
 const match=/^\/api\/v2\/([a-z-]+)$/.exec(u.pathname);
 if(!match||!supported.has(match[1]))return json(res,404,{error:'not_found'});
 if(req.method==='OPTIONS'){res.statusCode=204;return res.end();}
 if(req.method!=='GET'){res.setHeader('Allow','GET, OPTIONS');return json(res,405,{error:'method_not_allowed'});}
 if(u.search.length>1024)return json(res,400,{error:'invalid_query'});
 if(match[1]==='health')return json(res,200,{status:'ok',api:'v2',data:'release-review-required'});
 // Do not expose upstream data, credentials, or proxy calls until provider permissions
 // and dataset licences have been verified and a reviewed implementation is committed.
 return json(res,503,{error:'data_release_pending',message:'Public data access has not been approved.'});
}
