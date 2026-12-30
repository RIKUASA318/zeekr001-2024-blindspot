package com.zeekrview.parked;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.hardware.display.DisplayManager;
import android.car.Car;
import static com.zeekrview.parked.Policy.*;
import static com.zeekrview.parked.DisplayService.running;

/** Drive the real activity click listeners, session, service and diagnostics against small doubles. */
public class Flow {
    static Main a;
    static void init(){a=new Main();a.onCreate(null);a.onResume();a.resize();
        assert !all().contains("高级面板")&&!all().contains("设备检测")&&!all().contains("左后测试");
        assert !all().contains("全屏后视")&&all().contains("打灯补盲");
        assert !all().contains("日间")&&!all().contains("跟随系统")&&!all().contains("夜间");
        tap("左后影像");assert a.section==1&&a.testSide==1&&Video.current==0;tap("首页");
        tap("右后影像");assert a.section==1&&a.testSide==2&&Video.current==0;tap("首页");
        assert !all().contains("转向演示");
        assert Main.inFan(125,221,false)&&Main.inFan(125,221,true)&&!Main.inFan(1,1,false)&&!Main.inFan(249,319,true);
        TurnLogic check=new TurnLogic();
        for(int n=0;n<4;n++)check.sample(n%2,n/2,n*100,"");
        assert !check.reviewReady(300,true);
        for(int n=4;n<=20;n++)check.sample(0,0,n*100,"");
        assert check.reviewReady(2000,true)&&!check.reviewReady(2000,false)&&!check.reviewReady(2600,true);
        check.sample(-1,-1,2050,"挡位无效");check.sample(0,0,2100,"");
        assert !check.reviewReady(2100,true);
        tap("影像");tap("转向演示");tap("紧急停止");assert !all().contains("转向演示 ·");
        assert a.carView==0;tap("左后区域");assert a.section==1&&a.testSide==1;tap("首页");
        tap("影像");tap("转向演示");assert all().contains("转向演示 · 左后");Handler.advance(2600);assert all().contains("转向演示 · 右后");
        tap("右后区域");assert a.section==1 && a.testSide==2;tap("首页");
        tap("影像");assert all().contains("悬浮窗设置");tap("选右后");assert a.testSide==2;tap("选左后");
        assert Main.useNight(0,0x23) && !Main.useNight(0,0x13);
        assert Main.useNight(2,0x13) && !Main.useNight(1,0x23);
        tap("设置");tap("设备与权限");assert all().contains("设备检测")&&all().contains("屏幕适配诊断");
        tap("方案与维护");tap("屏幕边距");tap("顶部增加");assert Hardware.reserve(a,0,1600)==128;tap("恢复自动");assert Hardware.reserve(a,0,1600)==120;tap("完成");assert all().contains("备份与更新");tap("显示与主题");
        tap("HUD 夜间柔光，已关闭");assert Hardware.prefs(a).getBoolean("hud_dim",false);
        tap("HUD 夜间柔光，已开启");assert !Hardware.prefs(a).getBoolean("hud_dim",false);
        tap("夜间");assert a.page.bgColor==Panel.BG;
        tap("日间");assert a.page.bgColor!=Panel.BG;
        tap("跟随系统");tap("影像");assert a.section==1;
        a.onConfigurationChanged(new android.content.res.Configuration());
        assert a.section==1;
        int before=DisplayManager.reads;tap("HUD");assert DisplayManager.reads>before;tap("设置");tap("影像与校准");DisplayManager.reads=before;tap("高级面板");
        tap("‹");assert !a.advanced;tap("高级面板");
    }
    static void redraw(){a.ui.removeCallbacks(a.loop);a.loop.run();}
    static String all(){
        StringBuilder s=new StringBuilder();
        for(View v:a.page.children)if(v instanceof TextView t)s.append(t.text).append('\n');
        return s.toString();
    }
    static void tap(String key){
        redraw();
        for(View v:a.page.children)if(v instanceof TextView t&&t.click!=null&&t.enabled&&t.visibility==0&&t.text.trim().equals(key)){
            t.click.onClick(t);redraw();return;
        }
        for(View v:a.page.children){
            if(key.equals(v.description)&&v.click!=null){v.performClick();redraw();return;}
            if(v instanceof TextView t&&t.click!=null&&t.enabled&&t.visibility==0&&t.text.trim().startsWith(key)){
                t.click.onClick(t);redraw();return;
            }
        }
        throw new AssertionError("Cannot tap "+key+"\n"+all());
    }
    static void issue(String code){assert a.trace.get("failure").startsWith(code):a.trace.get("failure");}
    static void quiet(){assert WindowManager.overlay==0&&WindowManager.hudOverlay==0&&Presentation.count==0&&Video.current==0;}
    static void off(){quiet();assert running==null;}
    static void light(int code,long ms){Car.code=code;Handler.advance(ms);}
    static void screenChecks(){
        int beforeHudReads=DisplayManager.reads;boolean prior=a.advanced;a.advanced=false;int pages=0;
        for(int[] d:new int[][]{{2560,1600,0,0,0,120,1320},{2560,1320,120,0,120,0,1320},
                {2560,1600,176,208,0,176,1216},{2560,1440,80,0,80,40,1320},
                {1080,1600,0,0,0,120,1320},{2560,1440,64,144,0},{2560,1232,64,0,64},{2560,1080,0,0,0},
                {1920,1080,0,0,0},{1640,900,0,0,0},{1280,1100,0,0,0},{1080,1200,0,0,0},
                {900,1280,48,90,0},{800,800,0,0,0},{1024,600,0,0,0},{720,1280,24,80,0}}){
            FrameLayout v=a.page;v.vw=d[0];v.vh=d[1];v.barTop=d[2];v.barBottom=d[3];v.originY=d[4];v.centerScreen=d.length>5;
            a.resize();
            if(v.centerScreen)assert a.safeTop==d[5]&&a.usableH==d[6];
            else assert a.safeTop==d[2]-d[4]&&a.usableH==d[1]-d[2]-d[3]+d[4];
            for(int i=0;i<8;i++){
                a.category=Math.max(0,i-3);a.section=Math.min(i,3);a.redraw();pages++;
                java.util.List<FrameLayout.LayoutParams> buttons=new java.util.ArrayList<>();
                for(View child:v.children){
                    FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)child.layout;
                    int x=lp.leftMargin,y=lp.topMargin,r=x+lp.width,b=y+lp.height;
                    assert x>=0&&r<=v.vw&&y>=a.safeTop&&b<=a.safeTop+a.usableH : v.vw+"x"+v.vh+" "+i+" "+x+","+y+" "+r+","+b;
                    if(child instanceof TextView t&&t.click!=null){
                        if(i>=3)assert t.foreground instanceof android.graphics.drawable.StateListDrawable;
                        for(FrameLayout.LayoutParams q:buttons)
                            assert r<=q.leftMargin||x>=q.leftMargin+q.width||b<=q.topMargin||y>=q.topMargin+q.height : "overlap "+t.text+" "+v.vw;
                        buttons.add(lp);
                    }
                }
            }
        }
        a.advanced=prior;a.category=0;a.section=0;a.page.vw=1640;a.page.vh=900;a.page.barTop=a.page.barBottom=0;a.resize();
        a.page.centerScreen=true;
        Hardware.prefs(a).edit().putInt("safe_top",16).putInt("safe_bottom",-8).putInt("safe_side",24).apply();
        android.graphics.Rect edges=Hardware.visibleContent(a.page,2560,1600);
        assert edges.top==136&&edges.bottom==1448&&edges.left==24&&edges.right==2536;
        a.page.barTop=180;a.page.barBottom=200;a.page.vw=2560;a.page.vh=1600;
        edges=Hardware.visibleContent(a.page,2560,1600);
        assert edges.top==180&&edges.bottom==1400;
        a.page.centerScreen=false;a.page.barTop=a.page.barBottom=0;a.page.vw=1640;a.page.vh=900;
        Hardware.prefs(a).edit().remove("safe_top").remove("safe_bottom").remove("safe_side").apply();
        Box full=new Box(2560,1600);full.place(0,0);assert full.y>=120;
        full.place(0,3000);assert full.y+full.height<=1440;
        Box b=new Box(2560,1440,100,120,250);b.place(0,3000);
        assert b.x>=100&&b.y>=120&&b.y+b.height<=1190;
        assert DisplayManager.reads>beforeHudReads; // HUD preview queries attached displays.
        DisplayManager.reads=beforeHudReads;
        System.out.println("PASS "+pages+" dashboard layouts: bounds, text buttons, insets, overlay");
    }
    public static void main(String[] args){
        init();assert a.target==FLOAT;screenChecks();
        android.content.SharedPreferences pref=Hardware.prefs(a);
        pref.edit().putBoolean("launch_link",true).putBoolean("session_open",true).apply();
        assert DisplayService.recover(a) && !pref.getBoolean("launch_link",true) && !DisplayService.recover(a);
        pref.edit().putString("checked_build","old").apply();assert a.changedBuild();
        pref.edit().remove("checked_build").apply();assert !a.changedBuild();
        DisplayService.waiting=FLOAT;long nonce=DisplayService.pendingToken;a.emergency();
        assert DisplayService.waiting==-1 && nonce!=DisplayService.pendingToken;
        pref.edit().putInt("theme_mode",2).putBoolean("launch_link",true).apply();
        ConfigStore.replace(pref,java.util.Map.of("hl2",90,"hud_split",true));
        assert ConfigStore.available(pref) && !pref.contains("theme_mode") && !pref.getBoolean("launch_link",true);
        ConfigStore.replace(pref,null);
        assert !ConfigStore.available(pref) && !pref.contains("hl2") && pref.getInt("theme_mode",0)==2;
        Hardware.prefs(a).edit().putInt("theme_mode",2).apply();
        assert Panel.night(a) && a.dialogBuilder().style==1;
        Hardware.prefs(a).edit().putInt("theme_mode",1).apply();
        assert !Panel.night(a) && a.dialogBuilder().style==2;
        Hardware.prefs(a).edit().putInt("theme_mode",0).apply();
        int[] lDraft=HUD_DEFAULT.clone();lDraft[2]=5;lDraft[6]=120;
        Hardware.savePair(a,HUD_DEFAULT,lDraft,true);
        assert Hardware.hudFor(a,1)[2]==5 && Hardware.hudFor(a,1)[6]==120;
        assert Hardware.hudFor(a,2)[2]==83 && !Hardware.mirrorFor(a,1);
        Hardware.savePair(a,HUD_DEFAULT,lDraft,false);
        assert Hardware.hudFor(a,1)[2]==83;
        Box splitBox=Hardware.box(a);
        Hardware.prefs(a).edit().putBoolean("split_pos",true).apply();
        splitBox.locked=true;Preferences.position(a,splitBox,1);int startX=splitBox.x;
        Preferences.position(a,splitBox,2);assert splitBox.x>startX && splitBox.locked;
        Preferences.position(a,splitBox,1);assert splitBox.x==startX;
        Hardware.prefs(a).edit().putBoolean("split_pos",false).apply();
        // Verify V8 pruned buttons are removed and left-narrow / right-wide cards are applied
        String homeUi=all();
        for(String removed:new String[]{"转向灯诊断","中控预览","试显 15 秒","测试图","扫副屏","返回桌面","应用设置"}){
            assert !homeUi.contains(removed):"Removed button still present: "+removed;
        }
        boolean foundLeft=false,foundRight=false;
        for(View v:a.page.children){
            if(v.layout instanceof FrameLayout.LayoutParams lp&&lp.topMargin==121&&lp.height==625){
                if(lp.leftMargin==46&&lp.width==480)foundLeft=true;
                if(lp.leftMargin==546&&lp.width==1040)foundRight=true;
            }
        }
        assert foundLeft&&foundRight:"Expected left=480px and right=1040px cards";
        // Upgrade guard: legacy PREVIEW target saved in SharedPreferences falls back safely to FLOAT
        Hardware.prefs(a).edit().putInt("target",PREVIEW).apply();
        a.onPause();a.onDestroy();init();
        assert a.target==FLOAT;
        Policy.Box defBox=Hardware.box(a);
        assert defBox.width==681&&defBox.height==619&&defBox.x==152&&defBox.y==340&&defBox.locked&&defBox.adaptive;
        assert !Hardware.hudEnabled(a)&&Hardware.hudDisplay(a)==2;
        assert java.util.Arrays.equals(Hardware.hudBox(a),HUD_DEFAULT);
        assert !Hardware.baselineReady(a)&&!Hardware.splitMode(a);
        assert java.util.Arrays.equals(Hardware.centerEffective(a,false),BASE_VIEW_DEFAULT);
        assert java.util.Arrays.equals(Hardware.centerEffective(a,true),BASE_VIEW_DEFAULT);
        assert java.util.Arrays.equals(Hardware.hudEffective(a,false),BASE_VIEW_DEFAULT);
        assert java.util.Arrays.equals(Hardware.hudEffective(a,true),BASE_VIEW_DEFAULT);
        tap("悬浮权限");issue("F-A3");off();
        tap("开启打灯联动");issue("F-A1");off();
        assert Presentation.calls==0&&DisplayManager.reads==0&&WindowManager.calls==0;
        tap("悬浮诊断");assert all().contains("INTERNAL_SYSTEM_WINDOW")&&all().contains("SYSTEM_ALERT_WINDOW")&&all().contains("F-A1")&&all().contains("极氪权限页");
        tap("返回");tap("仪表显示");off();
        assert java.util.Arrays.equals(a.dash,new int[]{952,536,0,0,170,-25,-20,20,-20});
        tap("开启打灯联动");assert running.target==DASH;quiet();
        a.onPause();light(1,320);assert Presentation.count==1&&Video.current==1&&WindowManager.calls==0&&running.side==1;
        light(0,380);assert Presentation.count==1;Handler.advance(600);quiet();
        light(2,320);assert Presentation.count==1&&running.side==2;
        light(3,200);quiet();a.onResume();DisplayManager.dashboard=false;Handler.advance(600);off();
        issue("D-D2");tap("仪表诊断");assert all().contains("D-D2")&&all().contains("左右双")&&!all().contains("F-A1"):all();
        assert new Trace(a,FLOAT).get("last").startsWith("F-A1");
        tap("返回");tap("开启打灯联动");issue("D-D1");off();assert WindowManager.calls==0;
        tap("中控悬浮");issue("F-A1");AppOpsManager.op=0;DisplayManager.dashboard=true;Car.code=0;
        assert DisplayManager.mainReads==0;
        // Test window error paths via standalone 测试画面
        DisplayManager.center=false;
        tap("测试画面：关");issue("F-W1");off();assert WindowManager.calls==0;
        DisplayManager.center=true;WindowManager.reject=true;
        assert !Hardware.hudEnabled(a);
        int pc=Presentation.calls,dc=DisplayManager.reads;
        tap("测试画面：关");issue("F-W2");off();assert Presentation.calls==pc&&DisplayManager.reads==dc;
        WindowManager.reject=false;tap("测试画面：关");assert WindowManager.overlay==1&&Video.current==1;
        assert Hardware.box(a).locked;tap("解锁调整");assert !Hardware.box(a).locked;
        tap("锁定位置");assert Hardware.box(a).locked;
        tap("测试画面：开");off();assert a.trace.get("last").startsWith("F-W2")&&a.trace.get("failure").isEmpty();
        tap("测试画面：关");View.visible=false;Handler.advance(1300);View.visible=true;issue("F-W3");off();
        tap("测试画面：关");Handler.advance(50000);assert running.remainingTestSeconds()<=10;
        tap("右后 ▶");Handler.advance(11000);off();tap("◀ 左后");
        tap("开启打灯联动");quiet();tap("测试画面：关");
        Handler.advance(61000);assert running.auto&&!running.isTestShowing();quiet();
        light(1,300);assert WindowManager.overlay==1;Car.gear=-1;light(1,600);quiet();
        Car.gear=4;light(0,5500);light(1,300);assert WindowManager.overlay==1;
        light(0,1000);running.stop("test");redraw();
        // Turn-signal linked mode + gestures + lock
        Car.gear=2;tap("开启打灯联动");light(1,7000);quiet();assert running!=null;Car.gear=4;light(0,500);light(1,320);assert running.side==1;Car.gear=2;light(1,310);quiet();Car.gear=4;light(0,500);running.stop("test");redraw();
        tap("开启打灯联动");quiet();
        if(System.getenv("BENCH_TURN")!=null){
            // Same 880 offsets cover the old 80 ms and 55 ms cycles.
            long[] elapsed=new long[880];
            for(int j=0;j<elapsed.length;j++){
                light(0,1320+j);quiet();
                Car.code=1;
                int ms=0;
                while(WindowManager.overlay==0&&ms<500){Handler.advance(1);ms++;}
                assert running.side==1 && WindowManager.overlay==1;
                elapsed[j]=ms;
                light(0,2640-j-ms);quiet();
            }
            java.util.Arrays.sort(elapsed);
            System.out.println("Simulated signal to overlay request ms, n="+elapsed.length
                +" median="+elapsed[440]+" p95="+elapsed[835]+" max="+elapsed[879]);
            running.stop("benchmark");return;
        }
        light(1,260);assert WindowManager.overlay==1&&Video.current==1&&running.side==1;
        assert running.engine.metrics().contains("灯态采样至首帧");
        assert (running.lp.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)==0;
        assert running.lock.visibility==View.GONE&&running.corner.visibility==View.GONE;
        assert running.tagL.visibility==View.VISIBLE&&running.tagR.visibility==View.GONE&&running.tagL.text.equals("◀ 左后");
        assert ((FrameLayout.LayoutParams)running.tagL.layout).gravity==(Gravity.TOP|Gravity.LEFT);
        Video.repeating=true;Handler.advance(100);
        assert running.tagL.text.contains("核对");
        Video.repeating=false;Handler.advance(100);assert running.tagL.text.equals("◀ 左后");
        for(int pass=0;pass<1000;pass++){
            int next=2-pass%2;
            running.engine.select(next);
            assert running.side==next&&Video.lastSide==next;
            assert WindowManager.overlay==1&&Video.current==1;
            assert (running.tagL.visibility==View.VISIBLE)==(next==1);
            assert (running.tagR.visibility==View.VISIBLE)==(next==2);
        }
        System.out.println("PASS 1000 simulated selections with one mounted overlay and matching labels");
        assert running.lp.alpha==1f&&running.root.alpha==1f;
        light(0,400);assert WindowManager.overlay==1;light(1,250);assert WindowManager.overlay==1;
        light(0,920);quiet();light(2,300);assert WindowManager.overlay==1&&Video.current==1&&running.side==2;
        assert running.tagL.visibility==View.GONE&&running.tagR.visibility==View.VISIBLE&&running.tagR.text.equals("右后 ▶");
        assert ((FrameLayout.LayoutParams)running.tagR.layout).gravity==(Gravity.TOP|Gravity.RIGHT);
        assert running.lp.alpha==1f&&running.root.alpha==1f;
        tap("解锁调整");assert !Hardware.box(a).locked&&(running.lp.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)==0;
        assert running.lock.visibility==View.VISIBLE&&running.corner.visibility==View.VISIBLE&&running.root.clipOutline;
        int rx=running.box.x+running.box.width;
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,running.box.x+8,running.box.y+120,8,120));
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_MOVE,running.box.x+168,running.box.y+120,168,120));
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_UP,running.box.x+168,running.box.y+120,168,120));
        assert !running.box.adaptive&&running.crop()[0]>.1f&&running.box.cropFor(1)[2]<.9f&&running.box.x+running.box.width==rx;
        int wBeforeTap=running.box.width;
        float cx=running.box.width/2f,cy=running.box.height/2f;
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,500,500,cx,cy));
        Handler.advance(40);
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_UP,500,500,cx,cy));
        Handler.advance(80);
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,502,502,cx,cy));
        Handler.advance(40);
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_UP,502,502,cx,cy));
        assert running.box.width!=wBeforeTap&&!running.box.adaptive;
        Handler.advance(400);
        cx=running.box.width/2f;cy=running.box.height/2f;
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,500,500,cx,cy));
        Handler.advance(530);
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_UP,500,500,cx,cy));
        assert running.box.adaptive&&running.box.cropL==0f&&running.box.cropR==1f;
        running.lock.click.onClick(running.lock);
        assert Hardware.box(a).locked&&(running.lp.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)==0;
        assert running.lock.visibility==View.GONE&&running.corner.visibility==View.GONE&&running.border.visibility==View.GONE;
        int lx=running.box.x,ly=running.box.y,lw=running.box.width;
        assert !running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,lx+80,ly+80,80,80));
        assert !running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_MOVE,lx+240,ly+160,240,160));
        assert running.box.x==lx&&running.box.y==ly&&running.box.width==lw;
        AppOpsManager.op=2;Handler.advance(600);issue("F-A2");off();
        assert Presentation.calls==pc&&DisplayManager.reads==dc;
        // Dashboard test display & Presentation.reject -> D-W2 + target isolation
        tap("仪表显示");issue("D-D1");off();
        tap("HUD 调节");
        Presentation.reject=true;tap("测试画面：关");issue("D-W2");off();
        Presentation.reject=false;tap("测试画面：关");assert Presentation.count==1;
        int wc=WindowManager.calls;tap("中控悬浮");off();Handler.advance(8000);off();assert WindowManager.calls==wc;
        android.content.Context.camera=false;Handler.advance(1800);
        tap("获取相机权限");a.onRequestPermissionsResult(51,new String[0],new int[0]);issue("F-C1");off();
        AppOpsManager.op=3;android.content.Context.camera=true;Handler.advance(900);
        tap("开启打灯联动");off();issue("F-A1");assert a.trace.get("flow").contains("INTERNAL_SYSTEM_WINDOW");
        tap("悬浮诊断");assert all().contains("UID 10307")&&all().contains("制作者：@姚菊长");tap("返回");
        // Verify HUD, continuous test display, paired baseline/offset, and two-tier default lifecycle
        DisplayManager.hud=true;android.content.Context.camera=true;AppOpsManager.op=0;Car.code=0;
        assert all().contains("制作者：@姚菊长");
        assert Hardware.hudDisplay(a)==2&&!Hardware.hudLeftMirror(a)&&!Hardware.fabEnabled(a);
        tap("HUD 投屏：关");
        assert Hardware.hudEnabled(a)&&all().contains("HUD 投屏：开");
        // Standalone continuous blind-spot test display (no turn signal, no 15s auto-timeout, L/R switching)
        tap("测试画面：关");
        assert running!=null&&running.testMode&&running.isTestShowing()&&WindowManager.overlay==1&&Presentation.count==1;
        assert running.side==1&&Video.lastSide==1&&running.tagL.visibility==View.VISIBLE&&running.hudTagL.visibility==View.VISIBLE;
        Handler.advance(25000);
        assert running!=null&&running.isTestShowing()&&WindowManager.overlay==1&&Presentation.count==1;
        Video.delayed=true;
        tap("右后 ▶");
        Handler.advance(160);
        assert Video.latest.alpha==0f&&running.hudTexture.alpha==0f;
        Video.latest.afterSelection.run();
        assert Video.latest.alpha==0f;
        Video.delayed=false;Video.latest.afterSelection.run();
        assert Video.latest.alpha==1f&&running.hudTexture.alpha==1f;
        System.out.println("PASS simulated delayed switch masking and fresh-frame recovery on center and HUD");
        assert a.testSide==2&&running.side==2&&Video.lastSide==2&&running.tagR.visibility==View.VISIBLE&&running.hudTagR.visibility==View.VISIBLE;
        tap("◀ 左后");
        assert a.testSide==1&&running.side==1&&Video.lastSide==1;
        tap("测试画面：开");
        off();
        // Test display overlay while 打灯联动 is active, then seamless return to turn-signal listening
        tap("开启打灯联动");quiet();
        tap("测试画面：关");
        assert running!=null&&running.auto&&running.testOverride&&WindowManager.overlay==1&&Presentation.count==1&&running.side==1;
        tap("右后 ▶");
        assert running.side==2&&Video.lastSide==2;
        tap("测试画面：开");
        assert running!=null&&running.auto&&!running.testOverride;quiet();
        tap("◀ 左后");
        light(1,260);assert WindowManager.overlay==1&&Presentation.count==1&&running.hudDisplayId==2;
        assert running.hudRoot.bgColor==android.graphics.Color.TRANSPARENT&&running.hudBox.clipOutline;
        FrameLayout.LayoutParams hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==643&&hlp.topMargin==182&&hlp.width==249&&hlp.height==197;
        FrameLayout.LayoutParams tagLp=(FrameLayout.LayoutParams)running.hudTagL.layout;
        assert tagLp.height==24&&tagLp.gravity==(Gravity.TOP|Gravity.LEFT);
        assert running.hudTagL.visibility==View.VISIBLE&&running.hudTagR.visibility==View.GONE;
        // HUD box non-proportional height, fitMode, compact tag & per-row 默认
        tap("HUD 调节");
        int wBefore=hlp.width,hBefore=hlp.height,tagHBefore=tagLp.height;
        for(int k=0;k<10;k++)a.hudUp[1].click.onClick(a.hudUp[1]);
        redraw();
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        tagLp=(FrameLayout.LayoutParams)running.hudTagL.layout;
        assert a.hudBox[1]==55&&hlp.width==wBefore&&hlp.height>hBefore&&tagLp.height==tagHBefore;
        assert Video.lastFit==0;
        a.hudFitBtn.click.onClick(a.hudFitBtn);redraw();
        assert a.hudBox[5]==1&&Video.lastFit==1&&all().contains("拉伸填满");
        a.hudTagDec.click.onClick(a.hudTagDec);redraw();
        tagLp=(FrameLayout.LayoutParams)running.hudTagL.layout;
        assert a.hudBox[4]==55&&tagLp.height==Policy.hudTagHeight(55);
        assert a.hudReset[1].enabled&&a.hudTagReset.enabled;
        a.hudReset[1].click.onClick(a.hudReset[1]);
        a.hudTagReset.click.onClick(a.hudTagReset);
        redraw();
        assert a.hudBox[1]==HUD_DEFAULT[1]&&a.hudBox[4]==HUD_DEFAULT[4]&&!a.hudReset[1].enabled&&!a.hudTagReset.enabled;
        for(int k=0;k<10;k++)a.hudUp[1].click.onClick(a.hudUp[1]);
        a.hudTagDec.click.onClick(a.hudTagDec);redraw();
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        // Paired baseline & independent Center/HUD offsets
        tap("位置缩放");
        int wFull=hlp.width,hFull=hlp.height;
        a.viewUp[0].click.onClick(a.viewUp[0]);redraw();
        assert Video.lastHudL[0]==36&&Video.lastHudR[0]==36&&Video.lastCenterL[0]==35&&Video.lastCenterR[0]==35;
        a.viewDown[0].click.onClick(a.viewDown[0]);redraw();
        assert Video.lastHudL[0]==35&&Video.lastHudR[0]==35;
        tap("同步锁定");assert a.splitMode&&all().contains("拆分模式");
        tap("右后 ▶");
        a.viewUp[0].click.onClick(a.viewUp[0]);redraw();
        assert Video.lastHudL[0]==35&&Video.lastHudR[0]==36&&a.viewVal[0].text.equals("右+1% (36)");
        tap("设为基线");
        assert a.baselineReady&&Hardware.baselineReady(a);
        assert Video.lastHudL[0]==35&&Video.lastHudR[0]==36&&Video.lastCenterL[0]==35&&Video.lastCenterR[0]==36;
        assert a.hOffL[0]==0&&a.hOffR[0]==0&&a.cOffL[0]==0&&a.cOffR[0]==0;
        tap("拆分模式");assert !a.splitMode;
        tap("◀ 左后");
        assert a.viewVal[0].text.equals("0% (35/36)");
        a.viewUp[0].click.onClick(a.viewUp[0]);a.viewUp[0].click.onClick(a.viewUp[0]);
        a.viewDown[2].click.onClick(a.viewDown[2]);
        a.hudScaleDown.click.onClick(a.hudScaleDown);
        redraw();
        assert Video.lastHudL[0]==37&&Video.lastHudR[0]==38&&Video.lastCenterL[0]==35&&Video.lastCenterR[0]==36;
        assert Video.lastHudL[2]==139&&Video.lastHudR[2]==139&&a.hudBox[6]==75&&a.viewVal[0].text.equals("+2% (37/38)");
        for(int k=0;k<79;k++)a.viewDown[2].click.onClick(a.viewDown[2]);
        for(int k=0;k<15;k++)a.hudScaleDown.click.onClick(a.hudScaleDown);
        redraw();
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert Video.lastHudL[2]==60&&Video.lastHudR[2]==60&&a.hudBox[6]==60&&hlp.width<wFull&&hlp.height<hFull;
        assert Math.abs((hlp.width/(float)hlp.height)-(wFull/(float)hFull))<.03f;
        assert ((FrameLayout.LayoutParams)running.hudTagL.layout).height==Policy.hudTagHeight(55);
        assert a.hudScaleReset.enabled&&a.viewReset[0].enabled;
        a.hudScaleReset.click.onClick(a.hudScaleReset);redraw();
        assert a.hudBox[6]==HUD_DEFAULT[6]&&!a.hudScaleReset.enabled;
        tap("恢复基线");
        assert a.hOffL[0]==0&&a.hOffR[0]==0&&Video.lastHudL[0]==35&&Video.lastHudR[0]==36&&Video.lastHudL[2]==140;
        tap("旋转鱼眼");
        a.viewUp[3].click.onClick(a.viewUp[3]);a.viewDown[6].click.onClick(a.viewDown[6]);redraw();
        assert Video.lastHudL[3]==26&&Video.lastHudR[3]==26&&Video.lastHudL[6]==99&&Video.lastCenterL[3]==25&&Video.lastCenterL[6]==100;
        tap("画面裁切");
        a.viewDown[8].click.onClick(a.viewDown[8]);a.viewDown[10].click.onClick(a.viewDown[10]);redraw();
        assert Video.lastHudL[8]==99&&Video.lastHudL[10]==49&&Video.lastCenterL[8]==100&&Video.lastCenterL[10]==50;
        assert ((FrameLayout.LayoutParams)running.hudTagL.layout).gravity==(Gravity.TOP|Gravity.LEFT);
        tap("中控调节");tap("位置缩放");
        for(int k=0;k<15;k++)a.viewDown[0].click.onClick(a.viewDown[0]);
        redraw();
        assert Video.lastCenterL[0]==20&&Video.lastCenterR[0]==21&&Video.lastHudL[0]==35&&Video.lastHudR[0]==36;
        tap("设为基线");
        assert a.cBaseL[0]==20&&a.cBaseR[0]==21&&a.cOffL[0]==0&&a.hBaseL[0]==35&&a.hBaseR[0]==36;
        // Two-tier default lifecycle
        tap("解锁调整");
        running.box.size(520);running.sync(true);a.redraw();
        assert !Hardware.hasUserDefault(a);
        tap("设为默认");
        assert Hardware.hasUserDefault(a)&&!a.sizeResetBtn.enabled&&!a.viewReset[0].enabled;
        for(int k=0;k<8;k++)a.viewUp[0].click.onClick(a.viewUp[0]);
        running.box.size(600);running.sync(true);a.redraw();
        assert Video.lastCenterL[0]==28&&Video.lastCenterR[0]==29&&running.box.width==600;
        assert a.viewReset[0].enabled&&a.sizeResetBtn.enabled;
        a.viewReset[0].click.onClick(a.viewReset[0]);
        a.sizeResetBtn.click.onClick(a.sizeResetBtn);redraw();
        assert Video.lastCenterL[0]==20&&Video.lastCenterR[0]==21&&running.box.width==520;
        assert !a.viewReset[0].enabled&&!a.sizeResetBtn.enabled;
        tap("恢复初始默认");
        assert Hardware.hasUserDefault(a)&&!a.baselineReady;
        assert Video.lastCenterL[0]==35&&Video.lastCenterR[0]==35&&Video.lastHudL[0]==35&&Video.lastHudR[0]==35;
        assert running.box.width==681&&java.util.Arrays.equals(a.hudBox,HUD_DEFAULT);
        tap("恢复默认");
        assert a.baselineReady&&Video.lastCenterL[0]==20&&Video.lastCenterR[0]==21&&Video.lastHudL[0]==35&&Video.lastHudR[0]==36;
        assert running.box.width==520;
        tap("恢复初始默认");
        assert !a.baselineReady&&running.box.width==681&&java.util.Arrays.equals(a.hudBox,HUD_DEFAULT);
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        int hudWFixed=hlp.width,hudHFixed=hlp.height;
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_DOWN,running.box.x+8,running.box.y+120,8,120));
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_MOVE,running.box.x+208,running.box.y+120,208,120));
        running.gestures.onTouch(running.root,new MotionEvent(MotionEvent.ACTION_UP,running.box.x+208,running.box.y+120,208,120));
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.width==hudWFixed&&hlp.height==hudHFixed;
        tap("恢复初始默认");
        assert java.util.Arrays.equals(a.hudBox,HUD_DEFAULT)&&java.util.Arrays.equals(Hardware.hudBox(a),HUD_DEFAULT);
        light(0,920);quiet();light(2,300);assert WindowManager.overlay==1&&Presentation.count==1&&running.hudDisplayId==2;
        assert running.hudTagL.visibility==View.GONE&&running.hudTagR.visibility==View.VISIBLE;
        running.hudRoot.layoutListener.onLayoutChange(running.hudRoot,0,0,1280,720,0,0,1024,576);
        int[] exp=Policy.hudRect(1280,720,HUD_DEFAULT);
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==exp[0]&&hlp.topMargin==exp[1]&&hlp.width==exp[2]&&hlp.height==exp[3];
        // V10 Feature 2: HUD left-turn centerline symmetry switch (default OFF -> ON mirrors left turn across HUD midline, right turn stays right)
        running.hudRoot.layoutListener.onLayoutChange(running.hudRoot,0,0,1024,576,0,0,1280,720);
        light(0,920);quiet();light(1,300);assert running.side==1;
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==643&&hlp.width==249&&hlp.height==197;
        assert all().contains("（HUD覆盖不完美）");
        tap("左转对称左显：关");assert Hardware.hudLeftMirror(a)&&all().contains("左转对称左显：开")&&all().contains("（HUD覆盖不完美）");
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==132&&hlp.topMargin==182&&hlp.width==249&&hlp.height==197;
        // Local adjustment to HUD X on car dynamically mirrors left-turn HUD position across centerline
        tap("HUD 调节");tap("框与标签");
        a.hudDown[2].click.onClick(a.hudDown[2]);redraw(); // X 83% -> 82%
        int[] expMir=Policy.hudRect(1024,576,a.hudBox,true);
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==expMir[0]&&hlp.topMargin==expMir[1];
        // Switch to right turn -> HUD displays on right side at user's local position
        light(0,920);quiet();light(2,300);assert running.side==2;
        int[] expR=Policy.hudRect(1024,576,a.hudBox,false);
        hlp=(FrameLayout.LayoutParams)running.hudBox.layout;
        assert hlp.leftMargin==expR[0]&&hlp.width==expR[2];
        // Turn OFF left mirror & restore HUD X (HUD back to classic Presentation layer)
        a.hudReset[2].click.onClick(a.hudReset[2]);
        tap("左转对称左显：开");assert !Hardware.hudLeftMirror(a);
        tap("HUD 投屏：开");assert !Hardware.hudEnabled(a)&&Presentation.count==0&&WindowManager.overlay==1;
        tap("停止联动");off();
        // V10 Feature 1: Floating circular button (double-tap lock/unlock, move, proportional resize, single-tap Tesla fullscreen, close -> home desktop)
        tap("悬浮圆球：关");
        assert Hardware.fabEnabled(a)&&running!=null&&running.fabOnly&&running.fabRoot!=null&&running.fab.locked;
        assert running.fabHandle.visibility==View.GONE&&WindowManager.overlay==1&&Video.current==0;
        int fx0=running.fab.x,fy0=running.fab.y,fd0=running.fab.size;
        // Drag while locked does NOT move floating ball
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,fx0+30,fy0+30,30,30));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_MOVE,fx0-80,fy0-60,-80,-60));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,fx0-80,fy0-60,-80,-60));
        assert running.fab.x==fx0&&running.fab.y==fy0&&!running.teslaOpen;
        // Double-tap unlocks floating ball (does NOT open fullscreen)
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,fx0+30,fy0+30,30,30));
        Handler.advance(40);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,fx0+30,fy0+30,30,30));
        Handler.advance(90);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,fx0+32,fy0+31,32,31));
        Handler.advance(40);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,fx0+32,fy0+31,32,31));
        Handler.advance(350);
        assert !running.fab.locked&&running.fabHandle.visibility==View.VISIBLE&&!running.teslaOpen;
        // Move unlocked circular button
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,fx0+30,fy0+30,30,30));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_MOVE,fx0-120,fy0-90,-120,-90));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,fx0-120,fy0-90,-120,-90));
        assert running.fab.x<fx0&&running.fab.y<fy0;
        // Proportional resize via bottom-right handle
        int movedX=running.fab.x,movedY=running.fab.y;
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,movedX+fd0-5,movedY+fd0-5,fd0-5,fd0-5));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_MOVE,movedX+fd0+35,movedY+fd0+35,fd0+35,fd0+35));
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,movedX+fd0+35,movedY+fd0+35,fd0+35,fd0+35));
        assert running.fab.size>fd0&&running.fabLp.width==running.fab.size&&running.fabLp.height==running.fab.size;
        // Double-tap locks circular button again
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,movedX+40,movedY+40,40,40));
        Handler.advance(40);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,movedX+40,movedY+40,40,40));
        Handler.advance(90);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,movedX+41,movedY+41,41,41));
        Handler.advance(40);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,movedX+41,movedY+41,41,41));
        Handler.advance(350);
        assert running.fab.locked&&running.fabHandle.visibility==View.GONE&&!running.teslaOpen;
        // Single-tap opens in-app RearActivity (NOT an overlay window!), hides floating ball
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_DOWN,movedX+40,movedY+40,40,40));
        Handler.advance(40);
        running.fabGesture.onTouch(running.fabRoot,new MotionEvent(MotionEvent.ACTION_UP,movedX+40,movedY+40,40,40));
        Handler.advance(320);
        assert running.teslaOpen&&RearActivity.active!=null&&RearActivity.active.video!=null&&RearActivity.active.video.teslaMode&&Video.current==1;
        assert WindowManager.overlay==1&&running.fabRoot.visibility==View.GONE; // only hidden fab overlay; rearview is native Activity!
        // v3.10.9: In-app RearActivity fills horizontal width edge-to-edge (0 left/right insets), with WRAP_CONTENT pills
        RearActivity ra=RearActivity.active;
        assert ra.root.bgColor==Panel.BG&&ra.stageInsets[0]==0&&ra.stageInsets[2]==0&&ra.stageW==2560;
        ra.root.centerScreen=true;ra.layoutStage(2560,1600);
        assert ra.stageInsets[1]==120&&ra.stageInsets[3]==160&&ra.stageH==1320;
        ra.root.centerScreen=false;ra.layoutStage(2560,1440);
        FrameLayout.LayoutParams clp=(FrameLayout.LayoutParams)ra.closeBtn.layout;
        FrameLayout.LayoutParams rlp=(FrameLayout.LayoutParams)ra.rearTag.layout;
        assert clp.gravity==(Gravity.TOP|Gravity.LEFT)&&clp.height>=96&&clp.width==FrameLayout.LayoutParams.WRAP_CONTENT&&ra.closeBtn.minWidth>=260;
        assert rlp.gravity==(Gravity.TOP|Gravity.RIGHT)&&rlp.height>=96&&rlp.width==FrameLayout.LayoutParams.WRAP_CONTENT&&ra.rearTag.minWidth>=400;
        ra.zoomTag.click.onClick(ra.zoomTag);assert ra.video.zoom==1;
        ra.ratioTag.click.onClick(ra.ratioTag);assert ra.video.ratio==2;
        ra.leftTag.click.onClick(ra.leftTag);assert ra.video.focus==1;
        ra.onBackPressed();assert ra.video.focus==0 && !ra.closing;
        ra.rearTag.click.onClick(ra.rearTag);
        assert ra.video.forceRearTile8&&ra.rearTag.text.contains("8 号");
        ra.rearTag.click.onClick(ra.rearTag);
        assert !ra.video.forceRearTile8&&ra.rearTag.text.contains("3 号");
        // Tap close button -> closes RearActivity cleanly via finish() (NO removeTask), keeps DisplayService & floating ball alive, returns to desktop
        int homesBefore=android.content.Context.homeStarts;
        ra.closeBtn.click.onClick(ra.closeBtn);redraw();
        assert RearActivity.active==null&&!ra.removedTask&&DisplayService.running==running&&!running.teslaOpen&&Video.current==0&&running.fabRoot.visibility==View.VISIBLE;
        assert android.content.Context.homeStarts==homesBefore+1;
        // Transition from fabOnly -> 打灯联动 -> open RearActivity -> Car Home dock tap (onPause) exits cleanly without killing DisplayService!
        tap("开启打灯联动");assert running.auto&&!running.fabOnly&&running.fabRoot.visibility==View.VISIBLE;
        running.openTesla();redraw();
        RearActivity ra2=RearActivity.active;
        assert running.teslaOpen&&ra2!=null&&ra2.video.teslaMode;
        assert ra2.zoom==1 && ra2.ratio==2 && ra2.focus==0;
        ra2.onPause();redraw();
        assert RearActivity.active==null&&!ra2.removedTask&&DisplayService.running==running&&!running.teslaOpen&&running.auto&&!running.fabOnly&&Video.current==0&&running.fabRoot.visibility==View.VISIBLE;
        assert android.content.Context.homeStarts==homesBefore+1; // onPause does not hijack other dock app taps
        tap("停止联动");assert running!=null&&running.fabOnly&&running.fabRoot.visibility==View.VISIBLE&&Video.current==0;
        tap("悬浮圆球：开");assert !Hardware.fabEnabled(a);off();
        // Direct launch from Main「全屏后视」without service running -> close still returns straight to desktop
        tap("全屏后视");
        assert RearActivity.active!=null&&RearActivity.active.video.teslaMode&&Video.current==1;
        RearActivity.active.closeBtn.click.onClick(RearActivity.active.closeBtn);
        assert RearActivity.active==null&&Video.current==0&&android.content.Context.homeStarts==homesBefore+2;
        tap("开启打灯联动");assert running!=null;a.emergency();off();
        pref.edit().putString("checked_build","old").apply();Car.code=0;
        tap("‹");tap("首页");tap("驻车复核");assert running!=null && running.reviewSeconds()==60;
        Handler.advance(59000);assert running!=null;Handler.advance(1600);off();
        pref.edit().remove("checked_build").apply();
        tap("设置");tap("影像与校准");tap("高级面板");tap("测试画面：关");assert running.extendTest() && !running.extendTest();
        assert running.remainingTestSeconds()==120 && running.compareDefault();
        assert java.util.Arrays.equals(Video.lastCenterL,VIEW_DEFAULT);Handler.advance(3200);
        assert java.util.Arrays.equals(Video.lastCenterL,Hardware.centerEffective(a,false));
        PowerManager.interactive=false;Handler.advance(600);off();PowerManager.interactive=true;
        tap("开启打灯联动");tap("全屏后视");assert RearActivity.active!=null;
        Video.fail=true;Handler.advance(200);off();assert RearActivity.active==null;Video.fail=false;
        Box snapBox=new Box(1920,1080);snapBox.locked=false;snapBox.place(snapBox.margin+5,snapBox.top+4);snapBox.align();
        assert snapBox.x==snapBox.margin && snapBox.y==snapBox.top;
        Car.gear=-1;tap("开启打灯联动");light(1,1000);quiet();a.emergency();
        Car.gear=2;tap("测试画面：关");Handler.advance(2400);off();
        Car.gear=4;tap("测试画面：关");assert Video.current==1;Car.gear=2;Handler.advance(300);off();
        Car.gear=4;tap("全屏后视");assert RearActivity.active!=null;Car.gear=2;Handler.advance(300);off();assert RearActivity.active==null;Car.gear=4;
        Car.gear=4;Lamp gate=new Lamp(a,true);assert gate.safe(true);gate.close();assert !gate.safe(false);
        Car.gear=0;gate=new Lamp(a,true);assert !gate.safe(false);gate.close();
        Car.gear=8;gate=new Lamp(a,true);assert gate.safe(false) && !gate.safe(true);gate.close();Car.gear=4;
        Hardware.setHudEnabled(a,true);assert Hardware.hudEnabled(a);
        Build.FINGERPRINT="ota";assert !Hardware.hudEnabled(a);Build.FINGERPRINT="test";
        System.out.println("JVM activity / service simulation OK: V10 floating ball, RearActivity 3-cam, HUD Presentation & left-mirror, baseline/offsets and defaults.");
    }
}
