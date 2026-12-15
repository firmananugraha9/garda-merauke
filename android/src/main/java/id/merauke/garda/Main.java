package id.merauke.garda;
import android.app.*;
import android.os.*;
import android.content.SharedPreferences;
import android.widget.*;
import android.view.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import java.net.*;
import java.io.*;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.Executors;

public class Main extends Activity {
 LinearLayout page; SharedPreferences prefs; final java.util.concurrent.ExecutorService io=Executors.newSingleThreadExecutor();
 String uid="",token="",role=""; int teal=0xff0a596a;
 final String[] labels={"TEG INDUK R-S","TEG INDUK S-T","TEG INDUK T-R","TEG INDUK R-N","TEG INDUK S-N","TEG INDUK T-N","R INDUK","S INDUK","T INDUK","N INDUK"};
 String viewName="", refresh="";
 JSONObject selected;
 LinearLayout root, results;
 final AtomicBoolean syncing=new AtomicBoolean();
 final int ink=0xff173e47,muted=0xff506d73;
 public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("garda",MODE_PRIVATE);
  uid=prefs.getString("uid",""); role=prefs.getString("role","");
  token=prefs.getString("access",""); refresh=prefs.getString("refresh","");
  if(uid.isEmpty()) login(); else home();
 }
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int color,int radius){
  GradientDrawable bg=new GradientDrawable(); bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
 }
 void screen(String title){
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xfff1f5f4);
  root.setOnApplyWindowInsetsListener((v,i)->{root.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
  LinearLayout banner=new LinearLayout(this);banner.setOrientation(1);banner.setPadding(dp(20),dp(18),dp(20),dp(18));banner.setBackgroundColor(teal);
  root.addView(banner);page=banner;
  TextView brand=line("GARDA    /    UP3 MERAUKE");brand.setTextColor(0xffbce3dc);brand.setTextSize(12);brand.setLetterSpacing(.12f);
  TextView heading=line(title);heading.setTextColor(-1);heading.setTextSize(28);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  ScrollView scroll=new ScrollView(this);root.addView(scroll);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(page);setContentView(root);
 }
 TextView line(String s){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(ink);v.setPadding(dp(4),dp(5),dp(4),dp(5));page.addView(v);return v;
 }
 void section(String title){TextView t=line(title);t.setTextSize(19);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
 EditText field(String hint,int type){
  EditText v=new EditText(this);v.setSingleLine(true);v.setInputType(type);v.setTextColor(ink);v.setHintTextColor(muted);v.setHint(hint);v.setBackground(shape(-1,12));v.setPadding(dp(14),dp(12),dp(14),dp(12));v.setMinHeight(dp(48));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);page.addView(v,lp);return v;
 }
 void button(String s,Runnable action){
  Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(-1);b.setBackground(shape(teal,12));b.setMinHeight(dp(48));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);lp.bottomMargin=dp(5);page.addView(b,lp);b.setOnClickListener(v->action.run());
 }
 @Override public void onBackPressed(){
  if("form".equals(viewName)){new AlertDialog.Builder(this).setMessage("Keluar dari formulir pengukuran?").setNegativeButton("Lanjut isi",null).setPositiveButton("Keluar",(d,w)->detail(selected)).show();}
  else if("detail".equals(viewName)||"queue".equals(viewName))home();else super.onBackPressed();
 }
 void say(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
 interface Job{void run()throws Exception;}
 void work(Job j){io.execute(()->{try{j.run();}catch(Exception e){say(e.getMessage());}});}
 String request(String path,JSONObject body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(BuildConfig.URL+path).openConnection();try{c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setRequestProperty("apikey",BuildConfig.KEY);if(!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);if(body!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes("UTF-8"));}}int status=c.getResponseCode();if(status>=300)throw new IOException("Server "+status);Scanner sc=new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A");return sc.hasNext()?sc.next():"";}finally{c.disconnect();}}
 void login(){viewName="login";screen("Masuk ke GARDA");section("Akun petugas");EditText email=field("Username",1),pw=field("Kata sandi",129);button("Masuk",()->{String e=email.getText().toString().trim().toLowerCase(Locale.ROOT)+"@garda.invalid",p=pw.getText().toString();work(()->{JSONObject a=new JSONObject(request("/auth/v1/token?grant_type=password",new JSONObject().put("email",e).put("password",p)));token=a.getString("access_token");refresh=a.getString("refresh_token");String id=a.getJSONObject("user").getString("id");JSONArray prof=new JSONArray(request("/rest/v1/profiles?select=role",null));if(prof.length()!=1)throw new IOException("Profil belum ditetapkan");uid=id;role=prof.getJSONObject(0).getString("role");prefs.edit().putString("uid",uid).putString("role",role).putString("access",token).putString("refresh",refresh).apply();runOnUiThread(()->{home();scheduleSync();});});});}
 JSONArray arr(String key){try{return new JSONArray(prefs.getString(uid+key,"[]"));}catch(Exception e){throw new IllegalStateException(e);}}
 void save(String k,JSONArray a){if(!prefs.edit().putString(uid+k,a.toString()).commit())throw new IllegalStateException("Penyimpanan lokal gagal");}
 JSONArray fetch(String table)throws Exception{JSONArray all=new JSONArray();for(int n=0;;n+=500){JSONArray batch=new JSONArray(request("/rest/v1/"+table+"?select=*&order=id&limit=500&offset="+n,null));for(int i=0;i<batch.length();i++)all.put(batch.get(i));if(batch.length()<500)return all;}}
 void scheduleSync(){
  if(!syncing.compareAndSet(false,true)){say("Sinkronisasi sedang berjalan");return;}
  if(viewName.equals("home"))home();
  io.execute(()->{try{sync();prefs.edit().putString(uid+"sync",OffsetDateTime.now(java.time.ZoneOffset.ofHours(9)).toString().substring(0,16).replace('T',' ' )+" WIT").apply();}
   catch(Exception e){say("Sinkronisasi tertunda · "+e.getMessage());}
   finally{syncing.set(false);runOnUiThread(()->{if(viewName.equals("home"))home();});}});
 }
 void sync()throws Exception{
  if(refresh.isEmpty())throw new IOException("Masuk kembali untuk memperbarui sesi");
  JSONObject session=new JSONObject(request("/auth/v1/token?grant_type=refresh_token",new JSONObject().put("refresh_token",refresh)));
  token=session.getString("access_token");refresh=session.getString("refresh_token");
  prefs.edit().putString("refresh",refresh).putString("access",token).commit();
  while(true){
   JSONObject row; synchronized(this){row=arr("queue").optJSONObject(0);}
   if(row==null)break;
   try{request("/rest/v1/pengukuran",row);}
   catch(IOException e){if(!"Server 409".equals(e.getMessage()) || new JSONArray(request("/rest/v1/pengukuran?id=eq."+row.getString("id")+"&select=id",null)).length()!=1)throw e;}
   synchronized(this){JSONArray q=arr("queue");q.remove(0);save("queue",q);}
  }
  save("assets",fetch("gardu"));save("history",fetch("pengukuran"));
 }
 void backlog(){
  viewName="queue";screen("Antrean pengukuran");JSONArray q=arr("queue");
  if(q.length()==0)line("Semua pengukuran lokal sudah terkirim.");
  for(int i=0;i<q.length();i++){JSONObject r=q.optJSONObject(i);line(r.optString("gardu_id")+"  ·  "+r.optString("periode")+"\n"+r.optString("waktu"));}
  button("Kembali ke daftar gardu",this::home);
 }
 void home(){
  viewName="home";screen("Gardu saya");line(role.replace('_',' ')+"   ·   Sinkron terakhir: "+prefs.getString(uid+"sync","belum tersedia"));
  int pending=arr("queue").length();button(syncing.get()?"Menyinkronkan…":"Sinkronkan sekarang",this::scheduleSync);
  if(pending>0)button(pending+" pengukuran dalam antrean",this::backlog);
  JSONArray a=arr("assets");ArrayList<JSONObject> assets=new ArrayList<>();
  for(int i=0;i<a.length();i++){JSONObject g=a.optJSONObject(i);if("OPERATING".equals(g.optString("status"))&&!g.optString("nomor").startsWith("DUMMY"))assets.add(g);}
  assets.sort(Comparator.comparing(g->g.optString("nomor")));
  section("Daftar gardu · "+assets.size());EditText search=field("Cari nomor, penyulang atau ULP",1);results=new LinearLayout(this);results.setOrientation(1);page.addView(results);
  showAssets(assets,"");search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void afterTextChanged(Editable e){}public void onTextChanged(CharSequence s,int st,int before,int count){showAssets(assets,s.toString());}});
  button("Ganti akun",()->io.execute(()->{uid="";token="";refresh="";prefs.edit().remove("uid").remove("access").remove("refresh").apply();runOnUiThread(this::login);}));
 }
 void showAssets(List<JSONObject> assets,String query){
  results.removeAllViews();String needle=query.trim().toLowerCase(Locale.ROOT);int count=0;
  for(JSONObject g:assets){
   String text=g.optString("nomor")+"    ›\n"+g.optString("penyulang")+" · "+g.optString("unit");
   if(!text.toLowerCase(Locale.ROOT).contains(needle))continue;
   Button b=new Button(this);b.setAllCaps(false);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setPadding(dp(16),dp(12),dp(16),dp(12));b.setTextColor(ink);b.setBackground(shape(-1,12));b.setText(text);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);results.addView(b,lp);b.setOnClickListener(v->detail(g));if(++count==25)break;
  }
  TextView note=new TextView(this);note.setText(count==25?"Cari untuk mempersempit hasil.":count==0?"Belum ada gardu yang cocok.":"");results.addView(note);
 }
 void detail(JSONObject g){selected=g;viewName="detail";screen(g.optString("nomor"));line(g.optString("unit")+" · "+g.optString("penyulang")+" · "+g.optString("kva")+" kVA");line(g.optString("alamat",""));button("Kembali",this::home);if(role.equals("inspektor"))button("Input pengukuran",()->form(g));section("Histori pengukuran");ArrayList<JSONObject> rows=new ArrayList<>();for(String key:new String[]{"history","queue"}){JSONArray a=arr(key);for(int i=0;i<a.length();i++){JSONObject r=a.optJSONObject(i);if(g.optString("id").equals(r.optString("gardu_id")))rows.add(r);}}rows.sort((a,b)->b.optString("waktu").compareTo(a.optString("waktu")));if(rows.isEmpty())line("Belum ada histori untuk gardu ini.");for(JSONObject r:rows){line(r.optString("waktu")+" · "+r.optString("periode"));line("Beban "+r.optString("beban","—")+"% · Tidak seimbang "+r.optString("timpang","—")+"%");JSONObject n=r.optJSONObject("nilai");StringBuilder sb=new StringBuilder();for(String k:labels)sb.append(k).append("  ").append(n.optString(k,"—")).append("\n");line(sb.toString());}}
 synchronized void queue(JSONObject r){JSONArray q=arr("queue");q.put(r);save("queue",q);}
 void form(JSONObject g){viewName="form";screen("Ukur "+g.optString("nomor"));Spinner period=new Spinner(this);period.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"LWBP","WBP"}));page.addView(period);EditText[] fields=new EditText[labels.length];for(int i=0;i<labels.length;i++){if(i==0)section("Tegangan antar fasa");if(i==3)section("Tegangan fasa–netral");if(i==6)section("Arus induk");line(labels[i]+(i<6?" (V)":" (A)"));fields[i]=field("0,0",8194);}button("Simpan pengukuran",()->{try{double[] x=new double[labels.length];JSONObject n=new JSONObject();for(int i=0;i<x.length;i++){x[i]=Double.parseDouble(fields[i].getText().toString().replace(',','.'));if(!Double.isFinite(x[i])||x[i]<0)throw new NumberFormatException();n.put(labels[i],x[i]);}double avg=(x[6]+x[7]+x[8])/3,kva=g.optDouble("kva",0);JSONObject r=new JSONObject().put("id",UUID.randomUUID().toString()).put("gardu_id",g.getString("id")).put("periode",period.getSelectedItem()).put("waktu",OffsetDateTime.now(java.time.ZoneOffset.ofHours(9)).toString()).put("nilai",n);if(avg>0)r.put("timpang",100*(Math.abs(x[6]-avg)+Math.abs(x[7]-avg)+Math.abs(x[8]-avg))/(3*avg));if(kva>0)r.put("beban",100*(x[3]*x[6]+x[4]*x[7]+x[5]*x[8])/(1000*kva));queue(r);say("Tersimpan di perangkat");home();scheduleSync();}catch(Exception e){say("Periksa isian. "+e.getMessage());}});button("Batal",()->detail(g));}
}
