package se.sparningradio.diagnostics;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.net.*;
import android.os.*;
import android.telephony.*;
import android.view.*;
import android.widget.*;
import androidx.core.locationbutton.LocationButton;
import androidx.core.locationbutton.OnErrorListener;
import androidx.core.locationbutton.OnPermissionResultListener;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static se.sparningradio.diagnostics.Snapshot.Kind.*;
import static se.sparningradio.diagnostics.Snapshot.State.*;

public class MainActivity extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Snapshot radio=new Snapshot(), sky=new Snapshot();
    private final Map<Integer,String> status=new TreeMap<>();
    private final Set<Integer> pending=new HashSet<>();
    private LocationManager lm;
    private LinearLayout root;
    private TextView network, satellite, advice, progress;
    private String details="", approved;
    private int generation;
    private boolean visible;
    private Session session;
    private static long now(){return SystemClock.elapsedRealtime();}
    private boolean has(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    private boolean fine(){return has(Manifest.permission.ACCESS_FINE_LOCATION);}
    private boolean phone(){return has(Manifest.permission.READ_PHONE_STATE);}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(int id,int size){
        TextView t=new TextView(this);
        if(id!=0)t.setText(id);
        t.setTextSize(size);t.setAccessibilityHeading(size>=20);
        t.setPadding(0,dp(8),0,dp(8));root.addView(t);return t;
    }
    private void button(int id,Runnable action){
        Button b=new Button(this);b.setText(id);b.setAllCaps(false);b.setSingleLine(false);
        b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());root.addView(b);
    }
    private void toast(int id){Toast.makeText(this,id,Toast.LENGTH_LONG).show();}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        lm=getSystemService(LocationManager.class);
        ScrollView scroll=new ScrollView(this);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);root.setPadding(dp(20),dp(16),dp(20),dp(32));
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        setContentView(scroll);
        label(R.string.app_name,26);label(R.string.intro,16);
        LocationButton location=(LocationButton)getLayoutInflater().inflate(R.layout.location,root,false);
        location.setParentActivity(this);
        location.setOnPermissionResultListener(new OnPermissionResultListener(){
            public void onPermissionResult(boolean granted){if(!granted)toast(R.string.blocked);}
        });
        location.setOnErrorListener(new OnErrorListener(){
            public void onError(Throwable cause){runOnUiThread(()->toast(R.string.error));}
        });
        root.addView(location);
        button(R.string.phone,()->requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE},11));
        label(R.string.network,21);button(R.string.radio,this::measure);
        network=label(0,16);
        label(R.string.sat,21);
        button(R.string.start,this::start);button(R.string.stop,()->stop("Test stoppat"));
        progress=label(R.string.idle,16);progress.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        satellite=label(0,16);
        label(R.string.advice,21);advice=label(0,16);
        button(R.string.export,()->preview(false));button(R.string.share,()->preview(true));
        button(R.string.clear,this::clear);
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){
        super.onRequestPermissionsResult(code,p,g);
        if(code==1001&&!fine())toast(R.string.blocked);
    }
    private final Runnable tick=new Runnable(){
        public void run(){if(visible){display();main.postDelayed(this,1000);}}
    };
    @Override protected void onStart(){super.onStart();visible=true;tick.run();}
    @Override protected void onStop(){
        visible=false;main.removeCallbacks(tick);clear();super.onStop();
    }
    private void clear(){
        generation++;pending.clear();status.clear();radio.clear();sky.clear();details="";
        stop(getString(R.string.idle));completedWithoutFix=false;display();
    }
    private void display(){
        long t=now();
        StringBuilder text=new StringBuilder(Build.MODEL+" • Android "+Build.VERSION.RELEASE+
                " / API "+Build.VERSION.SDK_INT+"\nSäkerhetsnivå "+Build.VERSION.SECURITY_PATCH+"\n"+details);
        for(Map.Entry<Integer,String> e:status.entrySet())text.append("SIM "+e.getKey()+" • "+e.getValue()+"\n");
        network.setText(text.append(radio.render(t)).toString().trim());
        satellite.setText(sky.render(t).trim());
        String tips=radio.tips(t)+sky.tips(t);
        if(session==null && completedWithoutFix)tips+="• Ingen fix registrerad. Prova utomhus med fri sikt.";
        advice.setText(tips.isEmpty()?"Inga aktuella råd. Saknade eller äldre radiovärden bedöms inte.":tips.trim());
    }
    private void measure(){
        int token=++generation;
        pending.clear();radio.clear();status.clear();details="";
        try{
            ConnectivityManager cm=getSystemService(ConnectivityManager.class);
            Network n=cm.getActiveNetwork();
            NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);
            radio.add(NET,0,now(),n==null?0:1);
            if(c!=null){
                details=(c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"VPN":
                        c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":
                        c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Mobilnät":"Annat nät")+"\n";
                radio.add(VALID,0,now(),c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?1:0);
            }
        }catch(RuntimeException ex){radio.put(NET,0,now(),ERROR,null);}
        if(!phone()){radio.put(SIM,0,now(),DENIED,null);display();return;}
        try{
            SubscriptionManager manager=getSystemService(SubscriptionManager.class);
            if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED){
                radio.put(SIM,0,now(),DENIED,null);display();return;
            }
            List<SubscriptionInfo> list=manager.getActiveSubscriptionInfoList();
            radio.add(SIM,0,now(),list==null?null:list.size());
            if(list!=null){
                int index=0;
                for(SubscriptionInfo info:list)request(info,++index,token);
            }
        }catch(RuntimeException ex){radio.put(SIM,0,now(),ex instanceof SecurityException?DENIED:ERROR,null);}
        display();
    }
    private void request(SubscriptionInfo info,int index,int token){
        try{
            TelephonyManager tm=getSystemService(TelephonyManager.class).createForSubscriptionId(info.getSubscriptionId());
            details+="SIM "+index+(info.isEmbedded()?" • eSIM":" • fysiskt SIM")+" • "+info.getCarrierName()+"\n";
            try{
                String dataType=checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED
                        ?networkType(tm.getDataNetworkType()):"behörighet saknas";
                details+="Nät "+tm.getNetworkOperatorName()+" • SIM-land "+tm.getSimCountryIso()+
                        " • statuskod "+tm.getSimState()+" • datatyp "+dataType+"\n";
                radio.add(ROAM,index,now(),tm.isNetworkRoaming()?1:0);
            }catch(RuntimeException ex){radio.put(ROAM,index,now(),ERROR,null);}
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                radio.put(CELLS,index,now(),DENIED,null);return;
            }
            pending.add(index);status.put(index,"Väntar på modemet");
            long sent=now();
            tm.requestCellInfoUpdate(getMainExecutor(),new TelephonyManager.CellInfoCallback(){
                @Override public void onCellInfo(List<CellInfo> cells){
                    if(!accept())return;
                    try{
                        int count=0;boolean cached=false;
                        for(CellInfo cell:cells){
                            if(!cell.isRegistered())continue;
                            count++;
                            long at=Build.VERSION.SDK_INT>=30?cell.getTimestampMillis():cell.getTimeStamp()/1000000L;
                            cached|=at<sent||at>now();
                            readCell(cell,index,at);
                        }
                        radio.add(CELLS,index,now(),count);
                        status.put(index,count==0?"Inga registrerade celler":cached?
                                "Äldre eller okänd mättid. Uppdateringen kan vara begränsad.":"Svar från modemet");
                    }catch(RuntimeException e){fail(index,e);}
                    display();
                }
                private boolean accept(){return visible&&generation==token&&pending.remove(index);}
                @Override public void onError(int code,Throwable cause){
                    if(accept()){fail(index,cause);display();}
                }
            });
            main.postDelayed(()->{
                if(token==generation&&pending.remove(index)){
                    status.put(index,"Inget svar inom 10 s. Android kan begränsa täta anrop.");
                    radio.put(CELLS,index,now(),UNAVAILABLE,null);display();
                }
            },10000);
        }catch(RuntimeException ex){fail(index,ex);}
    }
    private String networkType(int type){
        switch(type){
            case TelephonyManager.NETWORK_TYPE_LTE:return "LTE";
            case TelephonyManager.NETWORK_TYPE_NR:return "NR";
            case TelephonyManager.NETWORK_TYPE_HSPA:case TelephonyManager.NETWORK_TYPE_HSPAP:
            case TelephonyManager.NETWORK_TYPE_UMTS:return "3G";
            case TelephonyManager.NETWORK_TYPE_EDGE:case TelephonyManager.NETWORK_TYPE_GPRS:return "2G";
            default:return "typkod "+type;
        }
    }
    private void fail(int index,Throwable e){
        pending.remove(index);status.remove(index);
        radio.put(CELLS,index,now(),e instanceof SecurityException?DENIED:ERROR,null);
    }
    private void readCell(CellInfo c,int i,long t){
        if(c instanceof CellInfoLte){
            CellSignalStrengthLte s=((CellInfoLte)c).getCellSignalStrength();
            radio.add(LTE,i,t,s.getRsrp());radio.add(RSRQ,i,t,s.getRsrq());radio.add(RSSNR,i,t,s.getRssnr());
        }else if(c instanceof CellInfoNr){
            CellSignalStrengthNr s=(CellSignalStrengthNr)((CellInfoNr)c).getCellSignalStrength();
            radio.add(NR,i,t,s.getSsRsrp());radio.add(SSQ,i,t,s.getSsRsrq());radio.add(SINR,i,t,s.getSsSinr());
        }else if(c instanceof CellInfoGsm)radio.add(GSM,i,t,((CellInfoGsm)c).getCellSignalStrength().getDbm());
        else if(c instanceof CellInfoWcdma)radio.add(UMTS,i,t,((CellInfoWcdma)c).getCellSignalStrength().getDbm());
    }
    private long fixTime;
    private boolean completedWithoutFix;
    private final class Session extends GnssStatus.Callback implements LocationListener {
        final long began=now();
        final Runnable timeout=()->{if(session==this)stop("60 sekunder har gått");};
        long satAt,firstAt;
        int seen,used;
        Double mean,first;
        Float accuracy;
        @Override public void onFirstFix(int ms){
            if(session!=this||first!=null||ms<0||ms>now()-began+1000)return;
            firstAt=now();first=ms/1000.0;update();
        }
        @Override public void onSatelliteStatusChanged(GnssStatus s){
            if(session!=this)return;
            satAt=now();seen=s.getSatelliteCount();used=0;
            double sum=0;int count=0;
            for(int i=0;i<seen;i++){
                if(s.usedInFix(i))used++;
                float cn=s.getCn0DbHz(i);
                if(Float.isFinite(cn)&&cn>=0){sum+=cn;count++;}
            }
            mean=count>0?sum/count:null;update();
        }
        @Override public void onLocationChanged(Location location){
            long t=location.getElapsedRealtimeNanos()/1000000L;
            if(session!=this||t<began||t<fixTime||t>now())return;
            fixTime=t;accuracy=location.hasAccuracy()?location.getAccuracy():null;
            if(first==null){firstAt=t;first=(t-began)/1000.0;}
            update();
        }
        @Override public void onProviderEnabled(String name){}
        @Override public void onProviderDisabled(String name){if(session==this)stop("GPS avstängd");}
        @Override public void onStatusChanged(String name,int status,Bundle data){}
        void update(){
            sky.clear();sky.add(SEEN,-1,satAt,satAt==0?null:seen);sky.add(USED,-1,satAt,satAt==0?null:used);
            sky.add(CN,-1,satAt,mean);sky.add(TTFF,-1,firstAt,first);
            sky.add(FIX,-1,fixTime,fixTime==0?null:1);sky.add(ACC,-1,fixTime,accuracy);
            display();
        }
    }
    private void start(){
        stop("");completedWithoutFix=false;sky.clear();fixTime=0;
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            sky.put(GPS,-1,now(),DENIED,null);progress.setText(R.string.blocked);display();return;
        }
        try{
            if(lm==null||!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){
                sky.put(GPS,-1,now(),UNAVAILABLE,null);progress.setText("Aktivera GPS i systeminställningarna.");display();return;
            }
            session=new Session();
            if(!lm.registerGnssStatusCallback(session,main))throw new IllegalStateException();
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,session,Looper.getMainLooper());
            main.postDelayed(session.timeout,60000);
            progress.setText("Test pågår • högst 60 s");session.update();
        }catch(RuntimeException e){
            sky.put(GPS,-1,now(),e instanceof SecurityException?DENIED:ERROR,null);
            stop("Testet kunde inte starta");
        }
    }
    private void stop(String message){
        Session old=session;session=null;
        if(old!=null){
            completedWithoutFix=fixTime==0&&now()-old.began>=1000;
            main.removeCallbacks(old.timeout);
            try{lm.removeUpdates(old);}catch(RuntimeException ignored){}
            try{lm.unregisterGnssStatusCallback(old);}catch(RuntimeException ignored){}
        }
        progress.setText(message);display();
    }
    private void preview(boolean share){
        if(radio.empty()&&sky.empty()){toast(R.string.empty);return;}
        String payload=(share?"Förklara enbart nedanstående mätvärden på svenska. Gissa inte orsaker.\n":"")
                +Snapshot.report(now(),radio,sky);
        new AlertDialog.Builder(this).setTitle(R.string.preview)
                .setMessage((share?getString(R.string.warning)+"\n\n":"")+payload)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(share?R.string.send:R.string.save,(dialog,which)->{
                    try{
                        if(share){
                            Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,payload);
                            startActivity(Intent.createChooser(send,getString(R.string.send)));
                        }else{
                            approved=payload;
                            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain")
                                    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"sparning-radio.txt"),20);
                        }
                    }catch(RuntimeException e){approved=null;toast(R.string.error);}
                }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=20)return;
        String payload=approved;approved=null;
        if(result!=RESULT_OK)return;
        if(payload==null||data==null||data.getData()==null||!"content".equals(data.getData().getScheme())){
            toast(R.string.error);return;
        }
        Uri uri=data.getData();
        new Thread(()->{
            try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                if(out==null)throw new IOException();
                out.write(payload.getBytes(StandardCharsets.UTF_8));
            }catch(IOException|RuntimeException e){runOnUiThread(()->toast(R.string.error));return;}
            runOnUiThread(()->toast(R.string.saved));
        }).start();
    }
}
