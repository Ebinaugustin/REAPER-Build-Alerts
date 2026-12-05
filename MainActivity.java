package com.forsoundly.reaperalerts;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity {
 static final int BACK=0xff111b1d, SURFACE=0xff1a282a, TEXT=0xffedf5f2, MUTED=0xffadc3be, MINT=0xff8bf1c7;
 LinearLayout root;
 TextView status,interval,notificationState;
 final TextView[] versions=new TextView[3];
 Button check,permission;
 boolean checking;
 SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->runOnUiThread(this::refresh);

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  Watch.channels(this);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BACK);
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(18),dp(20),dp(22));
  scroll.addView(root,new ScrollView.LayoutParams(-1,-2));
  scroll.setOnApplyWindowInsetsListener((view,insets)->{
   root.setPadding(dp(20)+insets.getSystemWindowInsetLeft(),dp(18)+insets.getSystemWindowInsetTop(),
    dp(20)+insets.getSystemWindowInsetRight(),dp(22)+insets.getSystemWindowInsetBottom());
   return insets;
  });
  setContentView(scroll);
  getWindow().setStatusBarColor(BACK);getWindow().setNavigationBarColor(BACK);
  TextView kicker=label("RELEASE WATCHER  /  01",12,MINT,true);kicker.setLetterSpacing(.11f);put(root,kicker,0);
  put(root,label("REAPER Build Alerts",30,TEXT,true),8);
  put(root,label("Build notifications only. No forum app, account, or installer downloads.",14,MUTED,false),6);
  put(root,label("NOTIFY ME ABOUT",12,MINT,true),24);
  for(int i=0;i<3;i++)addChannel(i);
  LinearLayout schedule=card();
  put(schedule,label("Background checks",17,TEXT,true),0);
  interval=label("",14,MUTED,false);put(schedule,interval,5);
  put(schedule,button("Check interval",this::chooseInterval),8);
  put(schedule,label("Android may delay background checks while the phone is idle or battery-restricted.",12,MUTED,false),6);
  put(root,schedule,18);
  status=label("",13,MUTED,false);put(root,status,14);
  check=button("Check now",this::manual);put(root,check,6);
  put(root,button("Test notification sound",this::chooseSound),3);
  notificationState=label("",12,MUTED,false);put(root,notificationState,10);
  permission=button("Enable notifications",this::askPermission);put(root,permission,4);
  put(root,label("Unofficial companion app. REAPER is made by Cockos.",11,MUTED,false),12);
  Watch.prefs(this).registerOnSharedPreferenceChangeListener(listener);
  boolean scheduled=Watch.schedule(this);
  refresh();
  if(!scheduled)status.setText("Android did not accept the background schedule.");
  if(Build.VERSION.SDK_INT>=33&&!Watch.permitted(this)&&!Watch.prefs(this).getBoolean("asked",false)){
   Watch.prefs(this).edit().putBoolean("asked",true).apply();
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},31);
  }
  if(Watch.prefs(this).getLong("checked",0)==0)manual();
 }
 @Override protected void onResume(){super.onResume();Watch.schedule(this);if(root!=null)refresh();}
 @Override protected void onDestroy(){Watch.prefs(this).unregisterOnSharedPreferenceChangeListener(listener);super.onDestroy();}
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);refresh();
 }
 void addChannel(int group){
  LinearLayout shell=card();LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView name=label(Catalog.LABELS[group],17,TEXT,true);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  Switch enabled=new Switch(this);enabled.setChecked(Watch.enabled(this,group));enabled.setContentDescription(Catalog.LABELS[group]);
  enabled.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{MINT,0xff9baaa7}));
  enabled.setOnCheckedChangeListener((view,on)->{
   Watch.prefs(this).edit().putBoolean("enabled_"+group,on).apply();Watch.schedule(this);refresh();
  });
  header.addView(enabled,new LinearLayout.LayoutParams(-2,-2));put(shell,header,0);
  versions[group]=label("",13,MUTED,false);put(shell,versions[group],4);
  put(root,shell,7);
 }
 void refresh(){
  if(status==null||permission==null||root==null)return;
  SharedPreferences p=Watch.prefs(this);
  for(int i=0;i<3;i++){
   String v=p.getString("latest_"+i,"");
   versions[i].setText(Catalog.DESCRIPTION[i]+(v.isEmpty()?"":" · "+v));
  }
  int m=Watch.minutes(this);interval.setText("Every "+(m<60?m+" min":(m/60)+" h"+(m%60==0?"":" "+(m%60)+" min")));
  long when=p.getLong("checked",0);
  int result=p.getInt("result",0);
  String suffix=result==2?"":result==1?" · Some sources unavailable":result==3?" · Alerts paused":" · Could not verify sources";
  status.setText(checking?"Checking release sources…":when==0?"No checks yet":"Last check: "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(when))+suffix);
  boolean allowed=Watch.permitted(this);
  notificationState.setText(allowed?"Notification sounds follow Android sound and Do Not Disturb settings.":"Notifications are off in Android.");
  permission.setVisibility(allowed?View.GONE:View.VISIBLE);
 }
 void askPermission(){
  if(Build.VERSION.SDK_INT>=33&&shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)){
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},31);return;
  }
  startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
 }
 void manual(){
  if(checking)return;
  checking=true;check.setEnabled(false);refresh();
  Watch.executor.execute(()->{
   try{Watch.check(getApplicationContext(),true);}
   finally{runOnUiThread(()->{if(!isDestroyed()){checking=false;check.setEnabled(true);refresh();}});}
  });
 }
 void setInterval(int minutes){
  Watch.prefs(this).edit().putInt("minutes",minutes).apply();
  boolean ok=Watch.schedule(this);refresh();
  if(!ok)status.setText("Android did not accept the background schedule.");
 }
 void chooseInterval(){
  String[] choices={"15 minutes","1 hour","6 hours","12 hours","24 hours","Custom…"};
  int[] durations={15,60,360,720,1440};
  int i=0;while(i<durations.length&&durations[i]!=Watch.minutes(this))i++;
  new AlertDialog.Builder(this).setTitle("Check interval").setSingleChoiceItems(choices,i,(dialog,selected)->{
   dialog.dismiss();if(selected<durations.length)setInterval(durations[selected]);else customInterval();
  }).setNegativeButton("Cancel",null).show();
 }
 void customInterval(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(8),dp(22),0);
  EditText hours=new EditText(this),mins=new EditText(this);
  for(EditText field:new EditText[]{hours,mins})field.setInputType(InputType.TYPE_CLASS_NUMBER);
  hours.setHint("Hours (0–168)");mins.setHint("Minutes (0–59)");
  int interval=Watch.minutes(this);hours.setText(String.valueOf(interval/60));mins.setText(String.valueOf(interval%60));
  box.addView(hours);box.addView(mins);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Custom interval").setView(box)
   .setNegativeButton("Cancel",null).setPositiveButton("Apply",null).create();
  d.setOnShowListener(dialog->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{
    int h=number(hours),m=number(mins);
    if(h>168||m>59||h*60+m<15||h*60+m>10080)throw new NumberFormatException();
    setInterval(h*60+m);d.dismiss();
   }catch(NumberFormatException e){mins.setError("Enter 15 minutes to 7 days; minutes must be 0–59.");}
  }));d.show();
 }
 int number(EditText edit){String value=edit.getText().toString().trim();return value.isEmpty()?0:Integer.parseInt(value);}
 void chooseSound(){
  new AlertDialog.Builder(this).setTitle("Test notification sound").setItems(Catalog.LABELS,(dialog,g)->{
   if(!Watch.test(this,g))Toast.makeText(this,"Enable notifications for this category in Android settings.",Toast.LENGTH_LONG).show();
  }).setNegativeButton("Cancel",null).show();
 }
 int dp(int px){return Math.round(px*getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color,boolean bold){
  TextView view=new TextView(this);view.setText(s);view.setTextSize(size);view.setTextColor(color);view.setLineSpacing(dp(2),1f);
  if(bold)view.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return view;
 }
 void put(LinearLayout parent,View child,int gap){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(child,lp);
 }
 LinearLayout card(){
  LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);v.setPadding(dp(14),dp(11),dp(14),dp(11));
  GradientDrawable bg=new GradientDrawable();bg.setColor(SURFACE);bg.setCornerRadius(dp(14));v.setBackground(bg);return v;
 }
 Button button(String text,Runnable action){
  Button v=new Button(this);v.setText(text);v.setAllCaps(false);v.setTextSize(14);v.setTextColor(MINT);
  v.setMinHeight(dp(44));v.setOnClickListener(b->action.run());return v;
 }
}
