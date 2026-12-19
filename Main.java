package dev.antu.talkview;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.biometrics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import static android.hardware.biometrics.BiometricManager.Authenticators.*;
import static android.view.View.*;

public final class Main extends Activity {
 static final String HOME="https://twostrangers.bd/";
 static final int BG=0xff101822, MINT=0xff65e0ca, TEXT=0xfff0f5ff, MUTED=0xffb6c5d5;
 static final int AUTH=BIOMETRIC_STRONG|DEVICE_CREDENTIAL;
 SharedPreferences prefs;
 LinearLayout root,bar,gate,err;
 FrameLayout surface;
 WebView web;
 ProgressBar progress;
 TextView lock;
 ScrollView welcome;
 boolean choosing=true;
 boolean reconnecting;
 CancellationSignal pending;
 boolean locked,full,active,failed;
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 TextView label(String text,int size,int color){
   TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);return v;
 }
 TextView button(String s,OnClickListener l){
   Button v=new Button(this);v.setText(s);v.setTextSize(14);v.setTextColor(MINT);v.setAllCaps(false);
   v.setBackgroundResource(android.R.drawable.list_selector_background);v.setMinWidth(0);v.setMinimumWidth(0);v.setPadding(dp(12),0,dp(12),0);v.setOnClickListener(l);return v;
 }
 LinearLayout panel(String title,String desc,String action,OnClickListener listener){
   LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setGravity(Gravity.CENTER);p.setBackgroundColor(BG);
   p.setPadding(dp(24),0,dp(24),0);p.addView(label(title,24,TEXT));
   TextView msg=label(desc,16,MUTED);msg.setPadding(0,dp(14),0,dp(14));p.addView(msg);
   p.addView(button(action,listener),-2,dp(52));return p;
 }
 @Override public void onCreate(Bundle b){
   super.onCreate(b);
   getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
   getWindow().setDecorFitsSystemWindows(false);
   prefs=getSharedPreferences("settings",0);locked=prefs.getBoolean("lock",false);
   root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
   root.setOnApplyWindowInsetsListener((v,i)->{
     Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
     v.setPadding(in.left,in.top,in.right,in.bottom);return WindowInsets.CONSUMED;
   });
   bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(12),0,dp(4),0);
   LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setGravity(Gravity.START);
   brand.addView(label("TalkView",17,TEXT),-2,-2);brand.addView(label("Unofficial viewer",11,MUTED),-2,-2);
   bar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
   lock=button("App lock",v->authenticate(true));bar.addView(lock,-2,dp(52));
   bar.addView(button("Full screen",v->immersive(true)),-2,dp(52));
   bar.addView(button("⋮",v->options()),dp(48),dp(52));TextView menu=(TextView)bar.getChildAt(3);menu.setTextSize(24);menu.setContentDescription("More options");
   root.addView(bar,-1,dp(56));progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
   root.addView(progress,-1,dp(3));surface=new FrameLayout(this);root.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
   err=panel("Page unavailable","Check your connection and try again.","Reload",v->load());surface.addView(err);err.setVisibility(GONE);
   gate=panel("TalkView is locked","Use your biometric or device screen lock to continue.","Unlock",v->authenticate(false));
   root.addView(gate,-1,-1);buildWelcome();setContentView(root);refresh();
   if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::back);
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void buildWelcome(){
   welcome=new ScrollView(this);
   welcome.setFillViewport(true);
   LinearLayout box=new LinearLayout(this);
   box.setOrientation(1);box.setGravity(Gravity.CENTER);
   box.setPadding(dp(24),dp(28),dp(24),dp(24));
   welcome.addView(box,new ScrollView.LayoutParams(-1,-2));
   root.addView(welcome,-1,-1);
   LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setGravity(Gravity.CENTER_HORIZONTAL);
   box.addView(col,new LinearLayout.LayoutParams(Math.min(dp(420),Math.max(dp(210),getResources().getDisplayMetrics().widthPixels-dp(48))),-2));
   ImageView logo=new ImageView(this);logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
   col.addView(logo,dp(82),dp(82));
   TextView title=label("TalkView",32,TEXT);title.setTypeface(Typeface.DEFAULT_BOLD);col.addView(title);
   col.addView(label("Unofficial viewer for twostrangers.bd  ·  18+",13,MUTED));
   TextView desc=label("Already have friends in Firefox?",19,TEXT);
   desc.setPadding(0,dp(32),0,dp(8));col.addView(desc);
   TextView copy=label("Try your regular Firefox session on this phone. Open Friends there to check your list.",15,MUTED);
   copy.setPadding(0,0,0,dp(20));col.addView(copy);
   action(col,"Use Firefox session",MINT,BG,v->firefoxTab());
   action(col,"Use built-in viewer",0xff23354a,TEXT,v->{choosing=false;refresh();if(web!=null)web.onResume();});
   TextView privacy=label("Firefox controls its own tab. TalkView’s app lock and screenshot protection only cover TalkView. The built-in viewer keeps separate site data.",13,MUTED);
   privacy.setPadding(dp(4),dp(10),dp(4),dp(8));col.addView(privacy);
   col.addView(button("App lock settings",v->authenticate(true)),-2,dp(52));
 }
 void action(LinearLayout col,String title,int fill,int ink,OnClickListener tap){
   TextView b=button(title,tap);b.setTextSize(16);b.setTextColor(ink);b.setTypeface(Typeface.DEFAULT_BOLD);
   android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
   bg.setColor(fill);bg.setCornerRadius(dp(16));
   b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),bg,null));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);
   b.setMinimumHeight(dp(56));col.addView(b,lp);
 }
 void firefoxTab(){
   if(locked||!active)return;
   Intent page=new Intent(Intent.ACTION_VIEW,Uri.parse(HOME)).setPackage("org.mozilla.firefox");
   Bundle extras=new Bundle();
   extras.putBinder("android.support.customtabs.extra.SESSION",null);
   extras.putInt("android.support.customtabs.extra.TOOLBAR_COLOR",BG);
   extras.putInt("android.support.customtabs.extra.TITLE_VISIBILITY",1);
   page.putExtras(extras);
   try{startActivity(page);}
   catch(ActivityNotFoundException|SecurityException ex){
     new AlertDialog.Builder(this).setTitle("Firefox unavailable")
       .setMessage("Check that standard Firefox is installed and enabled on this phone. You can also use the built-in viewer with its separate site data.")
       .setPositiveButton("Close",null).show();
   }
 }
 void options(){
   new AlertDialog.Builder(this).setTitle("TalkView").setItems(new String[]{"Reload website","Open homepage in browser","About and privacy","Reconnect friends","Open in Firefox","Use Firefox session"},(d,i)->{
     if(i==0){if(failed)load();else web.reload();}
     if(i==1)external(Uri.parse(HOME));
     if(i==3)reconnectPrompt();
     if(i==4)openFirefox();
     if(i==5)firefoxTab();
     if(i==2)new AlertDialog.Builder(this).setTitle("TalkView 1.2").setMessage("Independent viewer for twostrangers.bd. No affiliation with the site. For adults 18+ only.\n\nUse the website’s moon or sun icon to change its theme. The toolbar stays dark. Back exits full screen.\n\nCookies and site data stay in this app, separate from Firefox. Chats follow the site’s retention rules. Save the website’s friends backup code before uninstalling.\n\nApp lock uses Android authentication when you return from the background. It does not lock other browsers. Screenshots are disabled.").setPositiveButton("Close",null).show();
   }).show();
 }
 void openFirefox(){
   // Hand only the public homepage to Firefox. No recovery codes or profile data.
   try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(HOME)).setPackage("org.mozilla.firefox"));}
   catch(ActivityNotFoundException e){toast("Firefox unavailable. Try Open homepage in browser.");}
 }
 void reconnectPrompt(){
   new AlertDialog.Builder(this).setTitle("Reconnect friends")
    .setMessage("After the site accepts your backup code, reconnect to refresh the page and its connections. This ends any active chat. Cookies and local site data are kept.\n\nOpen Friends again after loading. Check the count, since nicknames stay on the original device. If the count is zero, check your original browser before trying another code.")
    .setNegativeButton("Cancel",null).setPositiveButton("Reconnect",(d,i)->reconnect()).show();
 }
 void reconnect(){
   if(locked||!active||web==null)return;
   CookieManager.getInstance().flush();
   WebView old=web;
   web=null;
   old.stopLoading();
   old.setWebChromeClient(null);
   old.setWebViewClient(new WebViewClient());
   surface.removeView(old);
   old.destroy();
   reconnecting=true;
   setup();
 }
 void refresh(){
   gate.setVisibility(locked?VISIBLE:GONE);surface.setVisibility(locked||choosing?GONE:VISIBLE);
   welcome.setVisibility(!locked&&choosing?VISIBLE:GONE);
   bar.setVisibility(locked||full||choosing?GONE:VISIBLE);lock.setText(prefs.getBoolean("lock",false)?"Lock on":"App lock");
   progress.setVisibility(GONE);
   if(!locked&&!choosing&&web==null)setup();
 }
 void authenticate(boolean change){
   if(pending!=null||!active)return;
   boolean enable=change&&!prefs.getBoolean("lock",false);
   if(getSystemService(BiometricManager.class).canAuthenticate(AUTH)!=BiometricManager.BIOMETRIC_SUCCESS){toast("Set up a device screen lock or strong biometric in Android settings.");return;}
   CancellationSignal token=new CancellationSignal();pending=token;
   new BiometricPrompt.Builder(this).setTitle(change?(enable?"Enable TalkView lock":"Disable TalkView lock"):"Unlock TalkView")
    .setAllowedAuthenticators(AUTH).build().authenticate(token,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
      public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
       if(pending!=token||!active)return;pending=null;
       if(change){prefs.edit().putBoolean("lock",enable).apply();toast(enable?"App lock enabled":"App lock disabled");}
       locked=false;refresh();
      }
      public void onAuthenticationError(int code,CharSequence msg){if(pending==token){pending=null;toast(msg.toString());}}
   });
 }
 void immersive(boolean on){
   full=on;bar.setVisibility(on||locked?GONE:VISIBLE);
   WindowInsetsController c=getWindow().getInsetsController();
   c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
   if(on){c.hide(WindowInsets.Type.systemBars());toast("Press Back to leave full screen");}else c.show(WindowInsets.Type.systemBars());
 }
 static boolean allowed(Uri u){return "https".equalsIgnoreCase(u.getScheme())&&"twostrangers.bd".equalsIgnoreCase(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443);}
 void external(Uri u){try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){toast("No browser available");}}
 void load(){failed=false;err.setVisibility(GONE);web.setVisibility(VISIBLE);web.loadUrl(HOME);}
 void setup(){
   web=new WebView(this);surface.addView(web,0,new FrameLayout.LayoutParams(-1,-1));
   web.setBackgroundColor(BG);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
   if(reconnecting)s.setCacheMode(WebSettings.LOAD_NO_CACHE);
   s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
   s.setSafeBrowsingEnabled(true);CookieManager.getInstance().setAcceptCookie(true);
   CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
   web.setWebChromeClient(new WebChromeClient(){
    public void onProgressChanged(WebView w,int n){progress.setProgress(n);progress.setVisibility(locked||choosing||failed||n==100?GONE:VISIBLE);}
   });
   web.setWebViewClient(new WebViewClient(){
     public void onPageFinished(WebView w,String url){
       if(w!=web||failed||!allowed(Uri.parse(url)))return;
       CookieManager.getInstance().flush();
       if(reconnecting){
         reconnecting=false;
         w.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
         if(active&&!locked)toast("Page loaded. Open Friends to check the list.");
       }
     }
     public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
       Uri u=r.getUrl();if(!r.isForMainFrame()||allowed(u))return false;
       if(r.hasGesture()&&"https".equalsIgnoreCase(u.getScheme()))external(u);
       return true;
     }
     public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
       if(w==web&&r.isForMainFrame()){failed=true;web.setVisibility(GONE);err.setVisibility(VISIBLE);progress.setVisibility(GONE);}
     }
   });load();
 }
 void back(){if(locked||choosing){moveTaskToBack(true);return;}
   if(full)immersive(false);
   else if(!failed&&web!=null&&web.canGoBack())web.goBack();
   else {choosing=true;if(web!=null)web.onPause();refresh();}}
 @Override public void onBackPressed(){back();}
 @Override protected void onStart(){super.onStart();active=true;if(web!=null&&!choosing)web.onResume();if(locked)authenticate(false);}
 @Override protected void onPause(){
   if(web!=null)CookieManager.getInstance().flush();
   super.onPause();
 }
 @Override protected void onStop(){
   active=false;if(pending!=null){pending.cancel();pending=null;}
   if(prefs.getBoolean("lock",false)){locked=true;refresh();}
   if(web!=null){web.onPause();CookieManager.getInstance().flush();}super.onStop();
 }
 @Override protected void onDestroy(){if(web!=null){surface.removeView(web);web.destroy();}super.onDestroy();}
}
