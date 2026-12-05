package com.forsoundly.reaperalerts;

import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

final class Watch {
 static final String OFFICIAL="https://www.reaper.fm/download.php";
 static final String TEST="https://www.landoleet.org/";
 static final ExecutorService executor=Executors.newSingleThreadExecutor();
 static final int JOB=7686;
 static final int DEFAULT_MINUTES=15;
 static final String[] TONES={"tone_candidate","tone_prerelease","tone_official"};
 static int minutes(Context c){return Math.min(10080,Math.max(15,prefs(c).getInt("minutes",DEFAULT_MINUTES)));}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("watch",Context.MODE_PRIVATE);}
 static boolean enabled(Context c,int group){return prefs(c).getBoolean("enabled_"+group,true);}
 static NotificationManager manager(Context c){return c.getSystemService(NotificationManager.class);}
 static boolean permitted(Context c){
  return (Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
   &&manager(c).areNotificationsEnabled();
 }
 static void channels(Context c){
  for(int i=0;i<3;i++){
   NotificationChannel channel=new NotificationChannel(Catalog.IDS[i],Catalog.LABELS[i],NotificationManager.IMPORTANCE_HIGH);
   channel.setDescription(Catalog.DESCRIPTION[i]);
   channel.setSound(Uri.parse("android.resource://"+c.getPackageName()+"/raw/"+TONES[i]),
    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
   channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
   manager(c).createNotificationChannel(channel);
  }
 }
 static boolean schedule(Context c){
  JobScheduler jobs=c.getSystemService(JobScheduler.class);
  if(!enabled(c,0)&&!enabled(c,1)&&!enabled(c,2)){jobs.cancel(JOB);return true;}
  long interval=minutes(c)*60000L;
  JobInfo previous=jobs.getPendingJob(JOB);
  if(previous!=null&&previous.getIntervalMillis()==interval)return true;
  return jobs.schedule(new JobInfo.Builder(JOB,new ComponentName(c,WatchJob.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
   .setPeriodic(interval).build())==JobScheduler.RESULT_SUCCESS;
 }
 static Notification event(Context c,int group,String title,String body){
  Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent p=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  return new Notification.Builder(c,Catalog.IDS[group]).setSmallIcon(R.drawable.ic_bell)
   .setContentTitle(title).setContentText(body).setContentIntent(p).setAutoCancel(true)
   .setCategory(Notification.CATEGORY_STATUS).setVisibility(Notification.VISIBILITY_PRIVATE)
   .setShowWhen(true).setColor(0xff78e5bb).build();
 }
 static boolean test(Context c,int group){
  if(!permitted(c))return false;
  channels(c);
  if(manager(c).getNotificationChannel(Catalog.IDS[group]).getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
  manager(c).notify(9950+group,event(c,group,"REAPER alert sound check",Catalog.LABELS[group]));
  return true;
 }
 static String fetch(String u,int max) throws IOException{
  HttpURLConnection conn=(HttpURLConnection)new URL(u).openConnection();
  conn.setConnectTimeout(6000);conn.setReadTimeout(6500);conn.setUseCaches(false);
  conn.setInstanceFollowRedirects(false);
  conn.setRequestProperty("User-Agent","REAPER Build Alerts (personal Android release watcher)");
  conn.setRequestProperty("Accept","text/html");
  conn.setRequestProperty("Cache-Control","no-cache");
  try{
   if(conn.getResponseCode()!=200)throw new IOException("HTTP "+conn.getResponseCode());
   try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] chunk=new byte[8192];
    while(out.size()<max){
     int n=in.read(chunk,0,Math.min(chunk.length,max-out.size()));if(n<0)break;out.write(chunk,0,n);
    }
    return out.toString(StandardCharsets.UTF_8.name());
   }
  }finally{conn.disconnect();}
 }
 static void update(Context c, int group,List<Catalog.Build> items,boolean mayAlert){
  SharedPreferences settings=prefs(c);
  List<String> keep=new ArrayList<>();
  String history=settings.getString("seen_"+group,"");
  Set<String> seen=new HashSet<>(Arrays.asList(history.split("\\|")));
  boolean baseline=settings.getBoolean("base_"+group,false);
  boolean sound=mayAlert&&baseline&&enabled(c,group)&&permitted(c);
  // Stable canonical version keys deduplicate platform downloads and archive moves.
  for(Catalog.Build b:items){
   if(!keep.contains(b.key()))keep.add(b.key());
  }
  for(String key:history.split("\\|"))if(!key.isEmpty()&&!keep.contains(key)&&keep.size()<150)keep.add(key);
  SharedPreferences.Editor edit=settings.edit();
  if(!items.isEmpty())edit.putString("latest_"+group,items.get(0).version);
  edit.putBoolean("base_"+group,true).putString("seen_"+group,String.join("|",keep)).apply();
  if(sound){
   for(int i=items.size()-1;i>=0;i--){
    Catalog.Build b=items.get(i);
    if(!seen.contains(b.key()))manager(c).notify(0x10000000|(b.key().hashCode()&0x0fffffff),
     event(c,group,"REAPER "+b.version+" is out",Catalog.LABELS[group]+" · Tap to view"));
   }
  }
 }
 static boolean check(Context c,boolean manual){
  SharedPreferences settings=prefs(c);
  int needed=0,succeeded=0;
  if(manual||enabled(c,2)){
   needed++;
   try{
    Catalog.Build build=Catalog.official(fetch(OFFICIAL,240000));
    if(build!=null){update(c,2,Collections.singletonList(build),true);succeeded++;}
   }catch(IOException ignored){}
  }
  if(manual||enabled(c,0)||enabled(c,1)){
   needed++;
   try{
    String live=fetch(TEST,185000);
    Map<String,Catalog.Build> builds=Catalog.testBuilds(live);
    if(builds.isEmpty()&&!live.contains("LANDOLEET"))throw new IOException("Index unavailable");
    boolean archiveOk=true;
    try{
     String archive=fetch(TEST+"old/?C=M;O=D",100000);
     Map<String,Catalog.Build> recent=Catalog.testBuilds(archive);
     if(recent.isEmpty())throw new IOException("Archive unavailable");
     recent.forEach((key,b)->builds.merge(key,b,(a2,b2)->a2.date.compareTo(b2.date)>=0?a2:b2));
    }
    catch(IOException ignored){archiveOk=false;}
    for(int g=0;g<2;g++){
     final int group=g;
     Map<String,Catalog.Build> chosen=new HashMap<>();
     for(Catalog.Build b:builds.values())if(b.group==group)chosen.put(b.key(),b);
     // Keep each category's independent first-run baseline. Never emit
     // the historical archive later if the first archival request failed.
     if(archiveOk||settings.getBoolean("base_"+g,false)){
      update(c,g,Catalog.ordered(chosen,30),true);
     }else if(!chosen.isEmpty()){
      settings.edit().putString("latest_"+g,Catalog.ordered(chosen,1).get(0).version).apply();
     }
    }
    if(archiveOk)succeeded++;
   }catch(IOException ignored){}
  }
  settings.edit().putLong("checked",System.currentTimeMillis()).putInt("result",
    needed==0?3:needed==succeeded?2:succeeded>0?1:0).apply();
  return needed==succeeded;
 }
}
