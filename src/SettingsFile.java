package com.zeekrview.parked;

import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
final class SettingsFile {
    static int type(String k){
        if(k.matches("avoid_mask|rear_zoom|rear_ratio|style|delay|curve|edge|opacity|theme_mode|tier|hl[236]|hb[0-6]|[ch][bo][LR]([0-9]|10)|d[0-8]"))return 1;
        if(k.matches("hud_dim|hud_plain|fade|split_pos|adaptive|lock|hud_split|hud_left_mirror|view_split|base_ready"))return 2;
        if(k.matches("size|hsize|x|y|tileAspect|c[LRBT]|left[12]|top[12]"))return 3;
        return 0;
    }
    static void write(Map<String,?> map,OutputStream out)throws IOException{
        Properties p=new Properties();
        p.setProperty("format","001-display-1");
        map.forEach((k,v)->{if(type(k)!=0)p.setProperty(k,v.toString());});
        if(p.size()==1)p.setProperty("theme_mode","0");
        p.store(out,"001 display preferences");
    }
    static Map<String,Object> read(InputStream in)throws IOException{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] buf=new byte[2048];
        for(int n;(n=in.read(buf))!=-1;){
            if(n==0||data.size()+n>32768)throw new IOException();
            data.write(buf,0,n);
        }
        Properties p=new Properties();
        p.load(new ByteArrayInputStream(data.toByteArray()));
        if(!"001-display-1".equals(p.remove("format")))throw new IOException();
        Map<String,Object> values=new HashMap<>();
        for(String k:p.stringPropertyNames()){
            String s=p.getProperty(k);
            switch(type(k)){
                case 1:
                    int v=Integer.parseInt(s);
                    if(k.matches("hb[0-6]|hl[236]")){
                        int index=k.charAt(2)-48;
                        if(v<Policy.HUD_MIN[index]||v>Policy.HUD_MAX[index])throw new IOException();
                    }
                    if(k.equals("avoid_mask")?(v<0||v>32767):(v < -10000||v>10000))throw new IOException();
                    if(k.matches("rear_zoom|rear_ratio|style|curve|theme_mode|tier")&&(v<0||v>2))throw new IOException();
                    if(k.matches("delay|edge|opacity")&&(v<0||v>3))throw new IOException();
                    values.put(k,v);break;
                case 2:
                    if(!s.equals("true")&&!s.equals("false"))throw new IOException();
                    values.put(k,Boolean.valueOf(s));break;
                case 3:
                    float f=Float.parseFloat(s);
                    if(!Float.isFinite(f)||f<0||f>(k.equals("tileAspect")?3f:1.001f))throw new IOException();
                    values.put(k,f);break;
                default:throw new IOException();
            }
        }
        if(values.isEmpty())throw new IOException();
        for(String pair:new String[]{"LR","TB"}){
            float lo=(Float)values.getOrDefault("c"+pair.charAt(0),0f);
            float hi=(Float)values.getOrDefault("c"+pair.charAt(1),1f);
            if(lo>=hi)throw new IOException();
        }
        return values;
    }
}
