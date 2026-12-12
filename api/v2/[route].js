// Same-origin API: execute the native Node provider adapters here.
// No forwarding to a second Vercel deployment; never expose provider auth to browser code.
import {handleRequest} from '../../web-service/server.mjs';

export default async function handler(request,response){
  const path=new URL(request.url||'/', 'http://localhost').pathname;
  if(!/^\/api\/v2\/[a-z][a-z0-9-]{0,40}$/.test(path)){
    response.writeHead(404,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'});
    return response.end(JSON.stringify({message:'Servis bulunamadı'}));
  }
  return handleRequest(request,response,{serverless:true});
}
