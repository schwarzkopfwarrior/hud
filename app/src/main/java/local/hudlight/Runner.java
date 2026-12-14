package local.hudlight;
import android.app.*;import android.content.*;import android.os.*;
public class Runner extends Service {
 static volatile Runner live;static volatile String status="Остановлено"; final Handler ui=new Handler(Looper.getMainLooper()); Link link; boolean ready;long until;String current="", currentApp="";int serial;boolean stopped;
 PowerManager.WakeLock wake; SharedPreferences prefs(){return getSharedPreferences("hud",0);} public IBinder onBind(Intent i){return null;}
 @Override public void onCreate(){super.onCreate();wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"HudLight:card");wake.setReferenceCounted(false);NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("link","Соединение с HUD",NotificationManager.IMPORTANCE_LOW));startForeground(2,new Notification.Builder(this,"link").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("HUD Light работает").setContentText("Открыть управление HUD").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());live=this;}
 @Override public int onStartCommand(Intent i,int f,int id){if(i==null){stopSelf();return START_NOT_STICKY;} String mac=prefs().getString("mac",""); if(!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(mac)){stopSelf();return START_NOT_STICKY;}
 int gen=++serial;if(link!=null)link.close();ready=false;until=0;current="";currentApp="";status="Соединение…";link=new Link(this,s->ui.post(()->{if(gen==serial)status=s;}),()->ui.post(()->{if(gen!=serial||stopped)return;ready=true;render();}));link.connect(mac);return START_NOT_STICKY;}
 public void show(String app, String msg){ui.post(()->{if(stopped||link==null)return;wake.acquire(15000);currentApp=app;current=msg;until=SystemClock.elapsedRealtime()+10000;render();ui.removeCallbacks(idle);ui.postDelayed(idle,10000);});}
 final Runnable idle=()->{current="";currentApp="";until=0;render();};
 void render(){if(!ready||stopped||link==null)return;boolean alert=SystemClock.elapsedRealtime()<until; link.display(Card.draw(prefs().getBoolean("large",false)?320:280,prefs().getBoolean("rotate",true),alert,currentApp,current),alert?100:1);}
 @Override public void onDestroy(){stopped=true;if(wake.isHeld())wake.release();serial++;live=null;ui.removeCallbacksAndMessages(null);if(link!=null)link.close();status="Остановлено";super.onDestroy();}
}
