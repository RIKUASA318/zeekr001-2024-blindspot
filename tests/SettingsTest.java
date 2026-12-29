package com.zeekrview.parked;
import java.util.*;
import java.io.*;
public class SettingsTest{
    public static void main(String[] args)throws Exception{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        SettingsFile.write(Map.of(),data);
        assert SettingsFile.read(new ByteArrayInputStream(data.toByteArray())).equals(Map.of("theme_mode",0));data.reset();
        Map<String,Object> m=new HashMap<>(Map.of("theme_mode",2,"size",.3f,"lock",true,"hb0",35,"left2",.99f));
        m.put("avoid_mask",32767);m.put("hud_dim",true);
        assert Policy.overlaps(Policy.DEFAULT_MASK,100,60,new int[]{39,20,10,10});
        assert !Policy.overlaps(Policy.DEFAULT_MASK,100,60,new int[]{40,20,10,10});
        m.put("hud_split",true);m.put("hl2",5);m.put("hl3",95);m.put("hl6",120);
        m.put("checked_build","private");m.put("boot_hint",true);
        SettingsFile.write(m,data);m.remove("checked_build");m.remove("boot_hint");
        assert SettingsFile.read(new ByteArrayInputStream(data.toByteArray())).equals(m);
        for(String bad:new String[]{"","avoid_mask=32768","avoid_mask=-1","rear_ratio=3","hl6=151","hb5=4","cL=0.9\ncR=0.6","size=NaN","lock=anything","delay=-1","theme_mode=9","boot_hint=true","x=1.7","x="+"9".repeat(33000)}){
            try{SettingsFile.read(new ByteArrayInputStream(("format=001-display-1\n"+bad).getBytes()));throw new AssertionError();}
            catch(IOException expected){}
        }
        for(int hold:new int[]{800,1000,1500,2000}){
            TurnLogic l=new TurnLogic(hold);
            l.sample(0,0,0,"");l.sample(1,0,80,"");l.sample(1,0,160,"");
            for(int t=240;t<160+hold;t+=80){l.sample(0,0,t,"");assert l.decision(t)==1;}
            assert l.decision(160+hold)==0;
            assert l.decision(160+hold+600)==-1;
        }
        TurnLogic stress=new TurnLogic();
        long at=0;
        for(int i=0;i<10000;i++){
            int side=1+(i%2);
            stress.sample(0,0,at,"");
            stress.sample(side==1?1:0,side==2?1:0,at+80,"");
            stress.sample(side==1?1:0,side==2?1:0,at+160,"");
            assert stress.decision(at+160)==side;
            assert stress.decision(at+661)==-1;
            stress.sample(1,1,at+680,"");assert stress.decision(at+680)==0;
            at+=2000;
        }
        System.out.println("PASS 10000 simulated left/right, stale signal and hazard cycles");
        System.out.println("PASS backup, invalid imports, 4 delay profiles, stale samples");
    }
}
