package com.forsoundly.reaperalerts;

import android.app.job.*;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public final class WatchJob extends JobService {
 private Future<?> task;
 private AtomicBoolean stopped;
 @Override public boolean onStartJob(JobParameters p){
  AtomicBoolean cancelled=new AtomicBoolean(false);
  stopped=cancelled;
  task=Watch.executor.submit(()->{
   boolean ok=false;
   try{ok=Watch.check(getApplicationContext(),false);}
   finally{if(!cancelled.get())jobFinished(p,!ok);}
  });
  return true;
 }
 @Override public boolean onStopJob(JobParameters p){
  if(stopped!=null)stopped.set(true);
  if(task!=null)task.cancel(true);
  return true;
 }
}
