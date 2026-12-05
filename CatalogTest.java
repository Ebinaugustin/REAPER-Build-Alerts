package com.forsoundly.reaperalerts;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
final class CatalogTest {
 static void must(boolean pass,String message){if(!pass)throw new AssertionError(message);}
 static String get(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  String[] fixture={
   "<a href=\"reaper786rc2_x64-install.exe\">rc</a> 2026-12-04 22:00",
   "<a href=\"reaper786rc2_universal.dmg\">rc</a> 2026-12-04 22:02",
   "<a href=\"reaper786+dev1204_linux_x86_64.tar.xz\">dev</a> 2026-12-04 22:04",
   "<a href=\"reaper787pre3-install.exe\">pre</a> 2026-12-04 22:01",
   "<a href=\"reaper787_x64-install.exe\">not yet released</a>",
   "<a href=\"reaper786rc2.ReaperLangPack\">not a build</a>"
  };
  Map<String,Catalog.Build> t=Catalog.testBuilds(String.join("\n",fixture));
  must(t.size()==3,"one alert for all platforms; numeric-only unpublished build not official");
  must(t.get("rc:7.86rc2").date.endsWith("22:02"),"newest platform timestamp");
  must(t.containsKey("pre:7.86+dev1204")&&t.containsKey("pre:7.87pre3"),"Dev and pre are not RC");
  must(Catalog.ordered(t,1).get(0).version.equals("7.86+dev1204"),"most recent by timestamp");
  must(Catalog.official("<span>DOWNLOAD REAPER Version</span> 7.88a: today").version.equals("7.88a"),"official version heading");
  must(Catalog.official("temporary error")==null,"no false official release");
  if(args.length==3){
   Catalog.Build official=Catalog.official(get(args[0]));
   Map<String,Catalog.Build> live=Catalog.testBuilds(get(args[1]));
   Map<String,Catalog.Build> archived=Catalog.testBuilds(get(args[2]).substring(0,100000));
   must(official!=null&&!live.isEmpty()&&!archived.isEmpty(),"actual sources must parse");
   System.out.println("Live official: "+official.version+"; latest development: "+Catalog.ordered(live,1).get(0).version+"; archive: "+archived.size()+" distinct builds");
  }
  System.out.println("PASS: classification, versions, platform deduplication, and source parsing");
 }
}
