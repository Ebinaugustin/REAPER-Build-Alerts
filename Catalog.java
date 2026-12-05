package com.forsoundly.reaperalerts;

import java.util.*;
import java.util.regex.*;

final class Catalog {
 static final String[] IDS={"rc","pre","official"};
 static final String[] LABELS={"Release candidates","Other pre-releases","Official releases"};
 static final String[] DESCRIPTION={"RC builds only","Dev and non-RC pre-release builds","Public stable versions only"};
 static final Pattern OFFICIAL=Pattern.compile("(?i)DOWNLOAD\\s+REAPER\\s+Version\\s+(\\d+\\.\\d+(?:\\.\\d+)?)([a-z]?)\\s*:");
 static final Pattern FILE=Pattern.compile("(?i)href=[\"'](?:[^/\"']*/)?reaper(\\d{3,5})(rc\\d+[a-z]?|pre\\d+[a-z]?|(?:\\+|%2b)dev\\d{4}[a-z]?)(?:[-_][^\"'<>]*)?\\.(?:exe|dmg|tar\\.xz|zip)[\"'][^\\r\\n]{0,750}");
 static final Pattern DATE=Pattern.compile("(20\\d{2}-\\d{2}-\\d{2} \\d{2}:\\d{2})");
 static final class Build {
  final String version, date; final int group;
  Build(String version,int group,String date){this.version=version;this.group=group;this.date=date;}
  String key(){return IDS[group]+":"+version;}
 }
 static Build official(String html) {
  Matcher m=OFFICIAL.matcher(html.replaceAll("<[^>]+>"," ").replace("&nbsp;"," "));
  if(m.find())return new Build(m.group(1)+m.group(2).toLowerCase(Locale.ROOT),2,"");
  return null;
 }
 static Map<String,Build> testBuilds(String html){
  Map<String,Build> out=new HashMap<>();
  Matcher m=FILE.matcher(html);
  while(m.find()){
   String digits=m.group(1),suffix=m.group(2).toLowerCase(Locale.ROOT).replace("%2b","+");
   String version=digits.substring(0,digits.length()-2)+"."+digits.substring(digits.length()-2)+suffix;
   Matcher date=DATE.matcher(m.group());
   Build b=new Build(version,suffix.startsWith("rc")?0:1,date.find()?date.group(1):"");
   Build old=out.get(b.key());
   if(old==null||old.date.compareTo(b.date)<0)out.put(b.key(),b);
  }
  return out;
 }
 static List<Build> ordered(Map<String,Build> map,int max){
  List<Build> result=new ArrayList<>(map.values());
  result.sort(Comparator.comparing((Build b)->b.date).thenComparing(b->b.version).reversed());
  return result.size()<=max?result:new ArrayList<>(result.subList(0,max));
 }
}
