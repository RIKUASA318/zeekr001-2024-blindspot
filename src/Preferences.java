package com.zeekrview.parked;

import android.content.Context;
import android.content.SharedPreferences;
import static com.zeekrview.parked.Policy.*;

final class Preferences {
    static final int[] DELAYS={800,1000,1500,2000};
    static final int[] COLORS={0x0054a5ff,0x006ce3c9,0x00ffac52,0x00ffffff};
    static final int[] OPACITY={0,80,160,255};
    static final String SURROUND="8", REAR="3";
    static int value(Context c,String key,int max){
        return clamp(Hardware.prefs(c).getInt(key,0),0,max);
    }
    static int border(Context c){
        int a=Hardware.prefs(c).getInt("opacity",2);
        return (OPACITY[clamp(a,0,3)]<<24)|COLORS[value(c,"edge",3)];
    }
    static int radius(Context c,int w,int h){
        return switch(value(c,"curve",2)){
            case 1->0;
            case 2->Math.min(60,Math.min(w,h)/5);
            default->cornerRadius(w,h);
        };
    }
    static boolean split(Context c,int side){
        return (side==1||side==2)&&Hardware.prefs(c).getBoolean("split_pos",false);
    }
    static void remember(Context c,Box b,int side){
        if(split(c,side))Hardware.prefs(c).edit().putFloat("left"+side,b.left()).putFloat("top"+side,b.up()).apply();
    }
    static void position(Context c,Box b,int side){
        if(!split(c,side))return;
        SharedPreferences p=Hardware.prefs(c);
        float x=p.getFloat("left"+side,side==1?0f:1f),y=p.getFloat("top"+side,.25f);
        boolean locked=b.locked;b.locked=false;
        b.place(b.margin+Math.round(x*(b.sw-b.width-2*b.margin)),b.top+Math.round(y*(b.limit-b.top-b.height)));
        b.locked=locked;
    }
}
