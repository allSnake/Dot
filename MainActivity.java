package de.dotwidget.app;

import android.Manifest;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.List;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int MINT=0xffbcebd4, FG=0xffe4ede7, MUTED=0xffaebdb4, BG=0xff191e1b;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root, taskList, notificationList, calendarList;
    private EditText message, taskInput;
    private String screen="dashboard", draft="", taskDraft="";
    private int calendarGeneration=0;
    private final Runnable tick=new Runnable(){public void run(){if("dashboard".equals(screen))renderNotifications();handler.postDelayed(this,3000);}};
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null){draft=state.getString("draft","");taskDraft=state.getString("taskDraft","");screen=state.getString("screen","dashboard");}if(state==null)route(getIntent());else if("compose".equals(screen))showComposer();else showDashboard();}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);rememberDrafts();route(i);}
    private void route(Intent i){String action=i.getAction();if("de.dotwidget.open".equals(action)&&openChat()){finish();return;}if("de.dotwidget.compose".equals(action))showComposer();else showDashboard();}
    @Override protected void onResume(){super.onResume();if("dashboard".equals(screen)&&taskList!=null){renderTasks();renderCalendar();renderNotifications();}DotWidget.refresh(this);handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);rememberDrafts();super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);worker.shutdownNow();super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle out){rememberDrafts();out.putString("screen",screen);out.putString("draft",draft);out.putString("taskDraft",taskDraft);super.onSaveInstanceState(out);}
    private void rememberDrafts(){if(message!=null)draft=message.getText().toString();if(taskInput!=null)taskDraft=taskInput.getText().toString();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable background(int color,int radius){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void base(String title,String subtitle){
        rememberDrafts();message=null;taskInput=null;taskList=null;notificationList=null;calendarList=null;
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=vertical();root.setPadding(dp(20),dp(20),dp(20),dp(24));scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());android.graphics.Insets keyboard=insets.getInsets(WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,Math.max(a.bottom,keyboard.bottom));}return insets;});scroll.requestApplyInsets();
        label(root,title,32,MINT,true);label(root,subtitle,14,MUTED,false);
    }
    private TextView label(LinearLayout l,String text,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,Typeface.BOLD);v.setPadding(0,dp(4),0,dp(4));l.addView(v);return v;}
    private LinearLayout card(String title,String subtitle){LinearLayout c=vertical();c.setPadding(dp(14),dp(12),dp(14),dp(14));c.setBackground(background(0xff27312b,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);root.addView(c,lp);label(c,title,20,MINT,true);label(c,subtitle,13,MUTED,false);return c;}
    private Button button(LinearLayout l,String text,boolean primary,View.OnClickListener listener){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?0xff15362a:FG);b.setBackground(background(primary?MINT:0xff39433e,18));b.setOnClickListener(listener);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);b.setMinHeight(dp(48));l.addView(b,p);return b;}
    private EditText editor(LinearLayout l,String hint,String value,boolean multi){EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setTextColor(Color.WHITE);e.setHintTextColor(MUTED);e.setTextSize(16);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|(multi?android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));e.setSingleLine(!multi);if(multi){e.setMinLines(3);e.setGravity(Gravity.TOP);}l.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
    private void showDashboard(){screen="dashboard";base("●  dot","Control Center · lokale Companion-App");
        button(root,"ChatGPT öffnen",true,v->openChat());button(root,"Nachricht vorbereiten",false,v->showComposer());
        LinearLayout tasks=card("Aufgaben","Nur lokale Liste – keine Synchronisierung mit dot.");taskInput=editor(tasks,"Neue Aufgabe",taskDraft,false);
        button(tasks,"Aufgabe hinzufügen",true,v->{String text=taskInput.getText().toString().trim();if(text.isEmpty()){taskInput.setError("Bitte Aufgabe eingeben");return;}LocalData.add(this,text);taskInput.setText("");taskDraft="";renderTasks();DotWidget.refresh(this);});taskList=vertical();tasks.addView(taskList);renderTasks();
        LinearLayout cal=card("Heutige Termine","Sichtbare, auf Android synchronisierte Kalender. Nur lesend.");calendarList=vertical();cal.addView(calendarList);renderCalendar();
        LinearLayout notes=card("ChatGPT-Mitteilungen","Aktive Android-Mitteilungen – nicht ausschließlich dot. Es werden nur Titel im Arbeitsspeicher verarbeitet.");notificationList=vertical();notes.addView(notificationList);renderNotifications();
        button(root,"Aktualisieren",false,v->{renderTasks();renderCalendar();renderNotifications();DotWidget.refresh(this);});
        button(root,"Widget hinzufügen",false,v->pinWidget());label(root,"Inoffiziell · kein API-Key · keine Internetberechtigung. Dot-Chat und Live-Aufgaben sind nicht direkt angebunden.",12,MUTED,false);
    }
    private void renderTasks(){if(taskList==null)return;taskList.removeAllViews();List<LocalData.Task> tasks=LocalData.tasks(this);label(taskList,LocalData.openCount(this)+" offen · "+tasks.size()+" insgesamt",13,MUTED,false);
        for(LocalData.Task t:tasks){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);CheckBox cb=new CheckBox(this);cb.setText(t.text);cb.setTextColor(FG);cb.setChecked(t.done);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(MINT));row.addView(cb,new LinearLayout.LayoutParams(0,-2,1));cb.setOnCheckedChangeListener((b,checked)->{LocalData.change(this,t.id,checked);renderTasks();DotWidget.refresh(this);});Button del=new Button(this);del.setText("×");del.setContentDescription("Aufgabe löschen: "+t.text);del.setMinWidth(0);del.setMinimumWidth(0);row.addView(del,new LinearLayout.LayoutParams(dp(48),dp(48)));del.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Aufgabe löschen?").setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,w)->{LocalData.change(this,t.id,null);renderTasks();DotWidget.refresh(this);}).show());taskList.addView(row);}
    }
    private void renderCalendar(){if(calendarList==null)return;final LinearLayout target=calendarList;final int generation=++calendarGeneration;target.removeAllViews();if(!LocalData.calendarAllowed(this)){label(target,"Kalenderzugriff ist deaktiviert.",14,FG,false);button(target,"Kalender freigeben",false,v->requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},40));button(target,"App-Berechtigungen öffnen",false,v->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));return;}label(target,"Termine werden gelesen …",14,MUTED,false);worker.execute(()->{LocalData.CalendarResult result=LocalData.today(this);runOnUiThread(()->{if(isDestroyed()||calendarList!=target||generation!=calendarGeneration)return;target.removeAllViews();if(result.error!=null)label(target,result.error,14,FG,false);else if(result.events.isEmpty())label(target,"Keine sichtbaren Termine heute.",14,FG,false);else for(LocalData.Event event:result.events)label(target,event.time()+"  ·  "+event.title,15,FG,false);});});}
    private void renderNotifications(){if(notificationList==null)return;List<String> notes=ChatNotifications.snapshot(this);String signature=String.valueOf(ChatNotifications.allowed(this))+String.valueOf(notes);if(signature.equals(notificationList.getTag()))return;notificationList.setTag(signature);notificationList.removeAllViews();if(notes==null)label(notificationList,ChatNotifications.allowed(this)?"Warte auf Android-Verbindung.":"Benachrichtigungszugriff ist deaktiviert.",14,FG,false);else{label(notificationList,notes.size()+" aktive Mitteilungen",14,FG,true);for(String title:notes)label(notificationList,title,14,FG,false);}button(notificationList,"Mitteilungszugriff verwalten",false,v->{if(ChatNotifications.allowed(this)){openNotificationSettings();return;}new AlertDialog.Builder(this).setTitle("Benachrichtigungszugriff").setMessage("Android gewährt dieser App einen allgemeinen Benachrichtigungszugriff. Unser Code filtert sofort nach ChatGPT, ignoriert andere Apps und speichert keine Mitteilungen dauerhaft. Auf Android können sensible Inhalte ausgeblendet sein. Du kannst die Freigabe jederzeit in den Einstellungen widerrufen.").setNegativeButton("Abbrechen",null).setPositiveButton("Einstellungen",(d,w)->openNotificationSettings()).show();});}
    private void openNotificationSettings(){try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(ActivityNotFoundException e){Toast.makeText(this,"Einstellung nicht verfügbar",Toast.LENGTH_SHORT).show();}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] results){super.onRequestPermissionsResult(r,p,results);if(r==40){renderCalendar();DotWidget.refresh(this);}}
    private void showComposer(){screen="compose";base("●  dot","Nachricht vorbereiten · im dot-Chat selbst einfügen und absenden.");button(root,"‹ Control Center",false,v->showDashboard());message=editor(root,"Was möchtest du dot fragen?",draft,true);button(root,"Kopieren & ChatGPT öffnen",true,v->{String text=message.getText().toString().trim();if(text.isEmpty()){message.setError("Bitte Nachricht eingeben.");return;}ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("dot Nachricht",text));if(openChat())Toast.makeText(this,"Kopiert – bitte im dot-Chat einfügen.",Toast.LENGTH_SHORT).show();});label(root,"Schnellvorlagen",18,MINT,true);button(root,"Bewerbungen",false,v->message.setText("Gibt es neue Rückmeldungen zu meinen Bewerbungen?"));button(root,"Tagesübersicht",false,v->message.setText("Gib mir eine kurze Übersicht meiner heutigen Termine und offenen Aufgaben."));button(root,"Aufgabenstatus von dot",false,v->message.setText("Welche Aufgaben bearbeitest du aktuell, was ist abgeschlossen und wo brauchst du meine Hilfe?"));button(root,"Neue E-Mails",false,v->message.setText("Gibt es wichtige neue E-Mails?"));}
    private void pinWidget(){AppWidgetManager m=getSystemService(AppWidgetManager.class);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,DotWidget.class),null,null);else Toast.makeText(this,"Homescreen lange drücken und dot Control Center auswählen.",Toast.LENGTH_LONG).show();}
    private boolean openChat(){Intent i=getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt");if(i!=null)try{startActivity(i);return true;}catch(ActivityNotFoundException ignored){}Toast.makeText(this,"Bitte installiere die offizielle ChatGPT-App.",Toast.LENGTH_LONG).show();return false;}
    @Override public void onBackPressed(){if("compose".equals(screen))showDashboard();else super.onBackPressed();}
}
