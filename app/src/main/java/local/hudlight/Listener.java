package local.hudlight;
import android.app.Notification;
import android.service.notification.*;
import android.content.SharedPreferences;
import android.os.*;
public class Listener extends NotificationListenerService {
 @Override public void onNotificationPosted(StatusBarNotification s){
 SharedPreferences p=getSharedPreferences("hud",0);if(!s.getPackageName().equals(p.getString("pkg","com.mattermost.rn")))return;
 Notification n=s.getNotification();if(n==null||s.isOngoing()||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return;
 Runner r=Runner.live;if(r==null)return;String text="";
 if(p.getBoolean("text",false)&&n.visibility!=Notification.VISIBILITY_SECRET){ CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE),body=n.extras.getCharSequence(Notification.EXTRA_TEXT);text=shorten(title)+"\n"+shorten(body); }
 r.show(text.trim()); }
 private String shorten(CharSequence c){return c==null?"":c.subSequence(0,Math.min(240,c.length())).toString();}
}
