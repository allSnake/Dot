package de.dotwidget.app;

import android.app.Notification;
import android.content.*;
import android.provider.Settings;
import android.service.notification.*;
import java.util.*;

public class ChatNotifications extends NotificationListenerService {
    private static final String CHAT="com.openai.chatgpt";
    private static volatile List<String> titles=null;
    static boolean allowed(Context c){
        String enabled=Settings.Secure.getString(c.getContentResolver(),"enabled_notification_listeners");
        if(enabled==null)return false;
        ComponentName target=new ComponentName(c,ChatNotifications.class);
        for(String s:enabled.split(":"))if(target.equals(ComponentName.unflattenFromString(s)))return true;
        return false;
    }
    static List<String> snapshot(Context c){List<String> current=titles;return allowed(c)&&current!=null?new ArrayList<>(current):null;}
    @Override public void onListenerConnected(){refresh();}
    @Override public void onListenerDisconnected(){titles=null;DotWidget.refresh(this);}
    @Override public void onNotificationPosted(StatusBarNotification sbn){if(CHAT.equals(sbn.getPackageName()))refresh();}
    @Override public void onNotificationRemoved(StatusBarNotification sbn){if(CHAT.equals(sbn.getPackageName()))refresh();}
    private void refresh(){
        List<String> out=new ArrayList<>();
        try {
            StatusBarNotification[] all=getActiveNotifications();
            if(all==null){titles=null;DotWidget.refresh(this);return;}
            for(StatusBarNotification n:all){
                if(!CHAT.equals(n.getPackageName()))continue;
                Notification notice=n.getNotification();if((notice.flags&Notification.FLAG_GROUP_SUMMARY)!=0)continue;
                CharSequence title=notice.extras==null?null:notice.extras.getCharSequence(Notification.EXTRA_TITLE);
                out.add(title==null||title.length()==0?"ChatGPT-Mitteilung":title.toString());
            }
            titles=out;
        }catch(RuntimeException e){titles=null;}
        DotWidget.refresh(this);
    }
}
