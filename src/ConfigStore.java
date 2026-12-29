package com.zeekrview.parked;

import android.content.SharedPreferences;
import java.util.Map;

/** One local undo point. The snapshot and display keys share a single editor. */
final class ConfigStore {
    private static final String PREVIOUS="undo.";
    static boolean available(SharedPreferences p){return p.getBoolean("has_undo",false);}
    private static void put(SharedPreferences.Editor e,String k,Object value){
        if(value instanceof Boolean b)e.putBoolean(k,b);
        else if(value instanceof Integer i)e.putInt(k,i);
        else if(value instanceof Float f)e.putFloat(k,f);
        else throw new IllegalArgumentException(k);
    }
    static void replace(SharedPreferences p,Map<String,Object> incoming){
        boolean undo=incoming==null;
        if(undo&&!available(p))return;
        Map<String,?> old=p.getAll();
        SharedPreferences.Editor e=p.edit();
        for(String k:old.keySet()){
            if(k.startsWith(PREVIOUS))e.remove(k);
            if(SettingsFile.type(k)!=0){
                e.remove(k);
                if(!undo)put(e,PREVIOUS+k,old.get(k));
            }
        }
        if(undo){
            for(String k:old.keySet()){
                if(!k.startsWith(PREVIOUS))continue;
                String name=k.substring(PREVIOUS.length());
                if(SettingsFile.type(name)!=0)put(e,name,old.get(k));
            }
        }else incoming.forEach((k,v)->{if(SettingsFile.type(k)!=0)put(e,k,v);});
        e.putBoolean("has_undo",!undo).putBoolean("launch_link",false).apply();
    }
}
