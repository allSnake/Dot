package de.dotwidget.app;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

final class LocalData {
    static final class Task {
        final String id, text; final boolean done;
        Task(String id, String text, boolean done) { this.id=id; this.text=text; this.done=done; }
    }
    static synchronized List<Task> tasks(Context c) {
        List<Task> out=new ArrayList<>();
        try {
            JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("tasks","[]"));
            for(int i=0;i<a.length();i++){ JSONObject o=a.getJSONObject(i); out.add(new Task(o.getString("id"),o.getString("text"),o.getBoolean("done"))); }
        } catch(JSONException e){ android.util.Log.e("dot","Aufgaben lesen fehlgeschlagen",e); }
        return out;
    }
    private static void save(Context c,List<Task> tasks) {
        JSONArray a=new JSONArray();
        for(Task t:tasks) { JSONObject o=new JSONObject(); try { o.put("id",t.id); o.put("text",t.text); o.put("done",t.done); a.put(o); } catch(JSONException e){ throw new IllegalStateException(e); } }
        c.getSharedPreferences("local",0).edit().putString("tasks",a.toString()).apply();
    }
    static synchronized void add(Context c,String text){ List<Task> a=tasks(c); a.add(new Task(UUID.randomUUID().toString(),text,false)); save(c,a); }
    static synchronized void change(Context c,String id,Boolean done){ List<Task> a=tasks(c); for(int i=0;i<a.size();i++){Task t=a.get(i);if(t.id.equals(id)){if(done==null)a.remove(i);else a.set(i,new Task(t.id,t.text,done));break;}}save(c,a); }
    static int openCount(Context c){int n=0;for(Task t:tasks(c))if(!t.done)n++;return n;}
    static boolean calendarAllowed(Context c){return c.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;}
    static final class Event {
        final String title; final long begin; final boolean allDay;
        Event(String title,long begin,boolean allDay){this.title=title;this.begin=begin;this.allDay=allDay;}
        String time(){return allDay?"Ganztägig":new SimpleDateFormat("HH:mm",Locale.GERMANY).format(new Date(begin));}
    }
    static final class CalendarResult {
        final String error; final List<Event> events;
        CalendarResult(String error,List<Event> events){this.error=error;this.events=events;}
    }
    static CalendarResult today(Context c){
        List<Event> events=new ArrayList<>();
        if(!calendarAllowed(c))return new CalendarResult("Kalender nicht freigegeben",events);
        Calendar start=Calendar.getInstance();start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);
        Calendar end=(Calendar)start.clone();end.add(Calendar.DATE,1);
        // All-day instances are UTC; query extra days and filter separately by local date.
        Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"));utc.clear();utc.set(start.get(Calendar.YEAR),start.get(Calendar.MONTH),start.get(Calendar.DAY_OF_MONTH));
        long utcStart=utc.getTimeInMillis();utc.add(Calendar.DATE,1);long utcEnd=utc.getTimeInMillis();
        Uri.Builder uri=CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri,Math.min(start.getTimeInMillis(),utcStart));ContentUris.appendId(uri,Math.max(end.getTimeInMillis(),utcEnd));
        String[] cols={CalendarContract.Instances.TITLE,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.ALL_DAY};
        try(Cursor cur=c.getContentResolver().query(uri.build(),cols,CalendarContract.Instances.VISIBLE+" = 1",null,CalendarContract.Instances.BEGIN+" ASC")){
            if(cur==null)return new CalendarResult("Kalender nicht erreichbar",events);
            while(cur.moveToNext()){
                long b=cur.getLong(1),e=cur.getLong(2);boolean all=cur.getInt(3)!=0;
                long lo=all?utcStart:start.getTimeInMillis(),hi=all?utcEnd:end.getTimeInMillis();
                if(b>=hi||e<lo||(e==lo&&b<lo))continue;
                String title=cur.getString(0);events.add(new Event(title==null||title.isEmpty()?"Termin":title,b,all));
            }
        }catch(RuntimeException e){return new CalendarResult("Kalender konnte nicht gelesen werden",new ArrayList<>());}
        return new CalendarResult(null,events);
    }
}
