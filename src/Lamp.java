package com.zeekrview.parked;
import android.content.Context;
import android.os.*;
import java.lang.reflect.Method;

/** Read only the integer pair verified on the owner's DHU. No permission changes or writes. */
final class Lamp implements Runnable {
    private final Context app;
    private final HandlerThread thread=new HandlerThread("001-TurnReader");
    private final Handler work;
    final TurnLogic logic;
    private Object car,manager;
    private Method read;
    volatile String terminal="";
    volatile String stage="启动读取";
    private volatile boolean closed;
    private final boolean onlyGear;
    private volatile long lastGear=-1;
    private volatile int gear;
    boolean safe(boolean parked){
        long stamp=lastGear,age=SystemClock.elapsedRealtime()-stamp;
        int value=gear;
        return !closed&&!reversing&&stamp>=0&&age>=0&&age<=500&&(value==4||(!parked&&(value==1||value==8)));
    }
    String status(){
        if(!reversing&&!safe(false))return "挡位超时，已暂停";
        return gearState;
    }
    Lamp(Context c){this(c,false);}
    private final boolean parkedProbe;
    Lamp(Context c,boolean gearOnly){this(c,gearOnly,false);}
    Lamp(Context c,boolean gearOnly,boolean probe){
        parkedProbe=probe;
        onlyGear=gearOnly;
        app=c.getApplicationContext();
        logic=new TurnLogic(Preferences.DELAYS[Preferences.value(c,"delay",3)]);
        thread.start();work=new Handler(thread.getLooper());work.post(this);
    }
    volatile String gearState="未获取挡位，无法确认倒车避让";
    // These reflection arguments are constant and only used by the sampling worker.
    private final Object[] gearArgs={0x11400400,0},leftArgs={0x401B,0},rightArgs={0x401C,0};
    private Object gears;
    private Method gearRead;
    private boolean gearKnown; volatile boolean reversing=true;
    private long retryGearAt;
    private boolean blocked(){
        if(gears==null && car!=null && SystemClock.elapsedRealtime()>=retryGearAt)connectGear();
        if(gears==null)return true;
        try{
            gear=(Integer)gearRead.invoke(gears,gearArgs);
            if(gear!=1&&gear!=2&&gear!=4&&gear!=8){gearState="挡位未知";return true;}
            gearKnown=true;
            lastGear=SystemClock.elapsedRealtime();
            gearState=gear==2?"倒车中，已暂停联动":gear==4?"P 挡 · 驻车":"非驻车挡位";
            return gear==2;
        }catch(Exception e){
            gearState=gearKnown?"挡位读取中断，已暂停联动":"挡位读取失败，避让未确认";
            gears=null;retryGearAt=SystemClock.elapsedRealtime()+5000;
            return true;
        }
    }
    private void connectGear(){
        retryGearAt=SystemClock.elapsedRealtime()+5000;
        try{
            Object property=Hardware.carApi(app).getMethod("getCarManager",String.class).invoke(car,"property");
            gearRead=property.getClass().getMethod("getIntProperty",int.class,int.class);
            gears=property;
        }catch(Exception ignored){
            gears=null;
            gearState=gearKnown?"挡位服务中断，已暂停联动":"未获取挡位，无法确认倒车避让";
        }
    }
    private void connect()throws Exception{
        stage="android.car.Car";
        Class<?> api=Hardware.carApi(app);
        stage="Car.createCar";
        car=api.getMethod("createCar",Context.class).invoke(null,app);
        if(car==null)throw new IllegalStateException("车辆服务未连接");
        gears=null;retryGearAt=0;
        if(onlyGear)return;
        stage="light_zeekr";
        manager=api.getMethod("getCarManager",String.class).invoke(car,"light_zeekr");
        if(manager==null)throw new IllegalStateException("车灯服务不可用");
        stage=manager.getClass().getSimpleName()+".getIntProperty";
        read=manager.getClass().getMethod("getIntProperty",int.class,int.class);
    }
    private int get(int id)throws Exception{
        stage=id==0x401B?"getIntProperty 0x401B 区 0":"getIntProperty 0x401C 区 0";
        Object value=read.invoke(manager,id==0x401B?leftArgs:rightArgs);
        if(!(value instanceof Integer))throw new IllegalArgumentException("灯态不是整数");
        return (Integer)value;
    }
    // Worker thread only. The UI always re-reads current gear and signal before displaying.
    volatile Runnable onChange;
    private int publishedGear=-1,publishedSide=-2;
    private void notifyChange(){
        Runnable callback=onChange;
        if(closed||callback==null)return;
        int g=safe(false)?gear:-1;
        int s=onlyGear||g<0?-1:logic.decision(SystemClock.elapsedRealtime());
        if(g==publishedGear&&s==publishedSide)return;
        publishedGear=g;publishedSide=s;
        callback.run();
    }
    public void run(){
        if(closed||!terminal.isEmpty())return;
        long delay=80;
        try{
            if(car==null)connect();
            long at=SystemClock.elapsedRealtime();
            boolean denied=blocked();
            if(SystemClock.elapsedRealtime()-at>500){denied=true;gearState="挡位读取超时，已暂停";}
            reversing=denied;
            if(onlyGear){if(!closed)work.postDelayed(this,80);return;}
            if(reversing||parkedProbe&&!safe(true)){
                logic.sample(-1,-1,SystemClock.elapsedRealtime(),gearState);
                if(!closed)work.postDelayed(this,160);
                return;
            }
            int l=get(0x401B),r=get(0x401C);
            long now=SystemClock.elapsedRealtime();
            if(!closed)logic.sample(l,r,now,now-at>TurnLogic.TTL?"读取超时 "+(now-at)+" ms":"");
        }catch(Exception|LinkageError ex){
            reversing=true;gearState="车辆服务中断，已暂停";
            if(!closed)logic.sample(-1,-1,SystemClock.elapsedRealtime(),stage+" · "+Hardware.explain(ex));
            disconnect();
            if(ex instanceof ClassNotFoundException||ex instanceof LinkageError||
                ex instanceof NoSuchMethodException||ex instanceof SecurityException||ex.getCause() instanceof SecurityException){
                gearState="车辆接口不可用，已暂停";
                terminal=stage+" · "+Hardware.explain(ex);
                return;
            }
            delay=1400;
        }finally{notifyChange();}
        if(!closed)work.postDelayed(this,delay);
    }
    private void disconnect(){
        if(car!=null)try{car.getClass().getMethod("disconnect").invoke(car);}catch(Exception|LinkageError ignored){}
        car=null;manager=null;read=null;
    }
    void close(){
        if(closed)return;
        closed=true;onChange=null;work.removeCallbacksAndMessages(null);
        work.post(()->{disconnect();thread.quitSafely();});
    }
}
