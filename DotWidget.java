package de.dotwidget.app;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;
import java.util.concurrent.*;

public class DotWidget extends AppWidgetProvider {
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    static void refresh(Context c){
        Intent i=new Intent(c,DotWidget.class).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,DotWidget.class)));c.sendBroadcast(i);
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){updateAsync(c,m,ids);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){updateAsync(c,m,new int[]{id});}
    private void updateAsync(Context c,AppWidgetManager m,int[] ids){
        if(ids.length==0)return;
        PendingResult result=goAsync(); Context app=c.getApplicationContext();
        WORK.execute(()->{try{render(app,m,ids);}finally{result.finish();}});
    }
    private static void render(Context c,AppWidgetManager m,int[] ids){
        int count=LocalData.openCount(c);List<String> notes=ChatNotifications.snapshot(c);LocalData.CalendarResult calendar=LocalData.today(c);
        for(int id:ids){
            RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_dot);
            v.setTextViewText(R.id.widget_tasks,count+" offene lokale Aufgaben");
            v.setTextViewText(R.id.widget_events,calendar.error==null?calendar.events.size()+" Termine heute":calendar.error);
            v.setTextViewText(R.id.widget_notes,notes==null?(ChatNotifications.allowed(c)?"ChatGPT: nicht verbunden":"Mitteilungen nicht freigegeben"):notes.size()+" aktive ChatGPT-Mitteilungen");
            int height=m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,110);
            v.setViewVisibility(R.id.widget_details,height>=175?View.VISIBLE:View.GONE);
            v.setOnClickPendingIntent(R.id.open_chat,action(c,"open",1));v.setOnClickPendingIntent(R.id.new_message,action(c,"compose",2));
            v.setOnClickPendingIntent(R.id.widget_header,action(c,"dashboard",3));v.setOnClickPendingIntent(R.id.widget_details,action(c,"dashboard",3));
            m.updateAppWidget(id,v);
        }
    }
    private static PendingIntent action(Context c,String action,int request){
        Intent i=new Intent(c,MainActivity.class).setAction("de.dotwidget."+action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c,request,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
