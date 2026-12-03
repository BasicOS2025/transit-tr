package org.transittr;
import android.content.*;import android.database.*;import android.database.MatrixCursor;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.provider.OpenableColumns;import java.io.*;
/** Explicit temporary file allowlist; camera output can be written only through a granted URI. */
public final class ShareProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 private File file(Uri uri,boolean cameraWrite)throws FileNotFoundException{
  if(uri==null||!(getContext().getPackageName()+".share").equals(uri.getAuthority()))throw new FileNotFoundException();
  String name=uri.getLastPathSegment();
  if(!"query.png".equals(name)&&!"backup.json".equals(name)&&!"stop-camera.jpg".equals(name))throw new FileNotFoundException();
  if(cameraWrite&&!"stop-camera.jpg".equals(name))throw new FileNotFoundException();
  File dir=new File(getContext().getCacheDir(),"share");
  if(cameraWrite&&!dir.exists()&&!dir.mkdirs())throw new FileNotFoundException();
  File f=new File(dir,name);
  if(!cameraWrite&&!f.isFile())throw new FileNotFoundException();
  return f;
 }
 public String getType(Uri u){if(u==null)return null;String n=u.getLastPathSegment();return "query.png".equals(n)?"image/png":"backup.json".equals(n)?"application/json":"stop-camera.jpg".equals(n)?"image/jpeg":null;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if("r".equals(mode))return ParcelFileDescriptor.open(file(u,false),ParcelFileDescriptor.MODE_READ_ONLY);
  if("w".equals(mode)||"wt".equals(mode)||"rw".equals(mode)||"rwt".equals(mode)){
   File f=file(u,true);
   return ParcelFileDescriptor.open(f,("rw".equals(mode)||"rwt".equals(mode)?ParcelFileDescriptor.MODE_READ_WRITE:ParcelFileDescriptor.MODE_WRITE_ONLY)|ParcelFileDescriptor.MODE_CREATE|ParcelFileDescriptor.MODE_TRUNCATE);
  }
  throw new FileNotFoundException();
 }
 public Cursor query(Uri u,String[] projection,String selection,String[] args,String order){try{File f;try{f=file(u,false);}catch(FileNotFoundException missing){f=file(u,true);}String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(cols);Object[] row=new Object[cols.length];for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))row[i]=f.getName();else if(OpenableColumns.SIZE.equals(cols[i]))row[i]=Long.valueOf(f.length());}c.addRow(row);return c;}catch(FileNotFoundException e){return null;}}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
