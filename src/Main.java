package com.zeekrview.parked;
import android.Manifest;
import android.content.res.Configuration;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import static com.zeekrview.parked.Policy.*;

public final class Main extends Panel {
    static final int HOME=0, REPORT=1;
    int tab=HOME,target=FLOAT,dashTab,panelSide,subTab,testSide=1,uBoxW=681;
    boolean live,denied,pendingCamera,pendingTest,pendingTesla,panelIsHud,baselineReady,splitMode,hasUserDef;
    int requestTarget=-1;
    int[] dash,hudBox,cBaseL,cBaseR,cOffL,cOffR,hBaseL,hBaseR,hOffL,hOffR,
        uDash,uHudBox,uCBaseL,uCBaseR,uCOffL,uCOffR,uHBaseL,uHBaseR,uHOffL,uHOffR;
    Box saved;
    Trace trace;
    private TextView cameraButton,overlayButton,diagnose,screenState,primary,status,
        activeRule,summary,details,lock,size,minus,plus,quick,hudSwitch,hudPick,hudLeftBtn,fabSwitch,teslaBtn,panelInfo;
    TextView saveDefBtn,restoreDefBtn,resetInitBtn,
        hudTagDec,hudTagVal,hudTagInc,hudTagReset,hudFitBtn,hudScaleDown,hudScaleVal,hudScaleUp,hudScaleReset,
        sizeResetBtn,testSwitch,testLeftBtn,testRightBtn,modeSwitch,setBaseBtn,restoreBaseBtn,resetBaseBtn;
    private final TextView[] views=new TextView[2],measure=new TextView[9],down=new TextView[9],up=new TextView[9];
    final TextView[] dashReset=new TextView[9],hudVal=new TextView[4],hudDown=new TextView[4],hudUp=new TextView[4],hudReset=new TextView[4],
        viewVal=new TextView[11],viewDown=new TextView[11],viewUp=new TextView[11],viewReset=new TextView[11];
    private final SeekBar[] bars=new SeekBar[9],hudBars=new SeekBar[4],viewBars=new SeekBar[11];
    private SeekBar width,hudScaleBar;
    private String info="";
    private int cycle;
    private Hardware.Overlay overlay;
    private boolean camera;
    private SharedPreferences store;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);store=Hardware.prefs(this);
        if(!store.contains("first_build"))store.edit().putString("first_build",Build.FINGERPRINT).apply();
        target=store.getInt("target",FLOAT);if(target!=FLOAT&&target!=DASH)target=FLOAT;
        if(state!=null){
            tab=state.getInt("tab",HOME)==REPORT?REPORT:HOME;
            dashTab=state.getInt("dashTab",0);panelSide=state.getInt("panelSide",0);subTab=state.getInt("subTab",0);
            testSide=state.getInt("testSide",1)==2?2:1;
            previewSide=state.getInt("previewSide",testSide);carView=clamp(state.getInt("carView",0),0,2);section=clamp(state.getInt("section",0),0,3);category=clamp(state.getInt("category",0),0,4);
            requestTarget=state.getInt("req",-1);pendingCamera=state.getBoolean("asking");pendingTest=state.getBoolean("askingTest");pendingTesla=state.getBoolean("askingTesla");
        }
        DisplayService f=DisplayService.running;
        if(f!=null){
            target=f.target==DASH?DASH:FLOAT;tab=HOME;
            if(f.testMode||f.testOverride)testSide=f.side==2?2:1;
        }
        trace=new Trace(this,target);reload();
    }
    void reload(){
        overlay=new Hardware.Overlay(this);camera=Hardware.camera(this);
        dash=Hardware.dash(this);hudBox=Hardware.hudBox(this);
        baselineReady=Hardware.baselineReady(this);splitMode=Hardware.splitMode(this);
        cBaseL=Hardware.centerBase(this,false);cBaseR=Hardware.centerBase(this,true);
        cOffL=Hardware.centerOff(this,false);cOffR=Hardware.centerOff(this,true);
        hBaseL=Hardware.hudBase(this,false);hBaseR=Hardware.hudBase(this,true);
        hOffL=Hardware.hudOff(this,false);hOffR=Hardware.hudOff(this,true);
        reloadUserDefaults();
        saved=Hardware.box(this);
    }
    private void reloadUserDefaults(){
        hasUserDef=Hardware.hasUserDefault(this);
        uBoxW=Hardware.userBoxWidth(this,681);
        uDash=Hardware.userDash(this);uHudBox=Hardware.userHudBox(this);
        uCBaseL=Hardware.userCenterBase(this,false);uCBaseR=Hardware.userCenterBase(this,true);
        uCOffL=Hardware.userCenterOff(this,false);uCOffR=Hardware.userCenterOff(this,true);
        uHBaseL=Hardware.userHudBase(this,false);uHBaseR=Hardware.userHudBase(this,true);
        uHOffL=Hardware.userHudOff(this,false);uHOffR=Hardware.userHudOff(this,true);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putInt("previewSide",previewSide);out.putInt("carView",carView);out.putInt("section",section);out.putInt("category",category);
        out.putInt("tab",tab);out.putInt("dashTab",dashTab);out.putInt("panelSide",panelSide);
        out.putInt("subTab",subTab);out.putInt("testSide",testSide);
        out.putInt("req",requestTarget);out.putBoolean("asking",pendingCamera);out.putBoolean("askingTest",pendingTest);out.putBoolean("askingTesla",pendingTesla);
        super.onSaveInstanceState(out);
    }
    private boolean firstResume=true;
    void emergency(){
        demoUntil=0;
        pendingCamera=pendingTest=pendingTesla=false;
        DisplayService.emergency(this);
        info="已紧急停止，打开应用时联动已关闭";
        refresh();
    }
    boolean changedBuild(){return Hardware.needsReview(this);}
    @Override protected void onResume(){
        super.onResume();live=true;reload();
        if(scale>0)resize();
        if(firstResume){
            if(!store.getBoolean("intro_v2",false)){
                dialogBuilder().setTitle("001补盲 "+appVersion()+" · 驻车使用")
                    .setMessage("① 设置中授权相机、悬浮窗，打开设备检测。\n② P 挡下测试左右画面。挡位不可用将暂停显示。\n③ HUD 默认关闭，确认副屏和避让区后再开启。\n④ 使用原厂环视前紧急停止。\n\n新增显示方案、离线报告和挡位保护。")
                    .setPositiveButton("知道了",(d,i)->store.edit().putBoolean("intro_v2",true).apply()).show();
            }
            firstResume=false;
            if(DisplayService.recover(this)){
                pendingCamera=pendingTest=pendingTesla=false;
                section=3;category=1;advanced=false;tab=HOME;Hardware.setHudEnabled(this,false);
                info="异常恢复 · 自动启动及 HUD 已关闭，请重新检查权限";
            }
            if(changedBuild())store.edit().putBoolean("launch_link",false).putBoolean("hud_enabled",false).apply();
            if(store.getBoolean("intro_v2",false)&&store.getBoolean("launch_link",false)&&target==FLOAT&&camera&&overlay.allowed
                    &&DisplayService.running==null&&!waiting()&&!pendingCamera
                    &&Build.FINGERPRINT.equals(store.getString("checked_build",""))){
                ui.post(()->{if(live&&!busy()&&DisplayService.running==null&&store.getBoolean("launch_link",false)&&!changedBuild())toggle();});
            }
        }
        resumeCamera();
        if((tab==REPORT||!advanced)&&scale>0)redraw();
        ui.removeCallbacks(loop);ui.post(loop);
    }
    @Override protected void onPause(){
        demoUntil=0;live=false;ui.removeCallbacks(loop);super.onPause();
    }
    @Override protected void onDestroy(){
        ui.removeCallbacksAndMessages(null);super.onDestroy();
    }
    @Override public void onBackPressed(){if(tab!=HOME)back();else if(!advanced&&section==3&&category==4){category=3;redraw();}else if(advanced)navigate(section);else super.onBackPressed();}
    final Runnable loop=new Runnable(){
        public void run(){
            if(!live)return;
            if(scale>0&&tab==HOME){
                if(++cycle%4==0){overlay=new Hardware.Overlay(Main.this);camera=Hardware.camera(Main.this);}
                refresh();
            }
            if(tab==HOME)ui.postDelayed(this,busy()||demoUntil>SystemClock.elapsedRealtime()?190:advanced?380:550);
            else ui.postDelayed(this,1200);
        }
    };
    private Playback current(){
        DisplayService f=DisplayService.running;return f==null?null:f.engine;
    }
    private boolean waiting(){return DisplayService.waiting>=0;}
    private boolean busy(){
        DisplayService f=DisplayService.running;
        return waiting()||current()!=null||(f!=null&&f.teslaOpen);
    }
    private Box box(){
        DisplayService f=DisplayService.running;
        if(f!=null&&f.target==FLOAT&&f.box!=null)saved=f.box;
        return saved;
    }
    void stopAll(String msg){
        DisplayService f=DisplayService.running;if(f!=null)f.stop(msg);
    }
    private void route(int t){
        if((t!=FLOAT&&t!=DASH)||target==t||waiting())return;
        stopAll("手动切换，原显示已停止");
        target=t;store.edit().putInt("target",t).apply();
        trace=new Trace(this,t);info="";dashTab=0;panelSide=0;subTab=0;pendingCamera=false;
        reload();redraw();
    }
    int section;
    boolean advanced;
    private TextView liveNote,action,secondary,rightPreview,mode;

    private void navigate(int index){
        section=index;demoUntil=0;carView=0;
        if(index==0)hintUntil=SystemClock.elapsedRealtime()+6500;
        advanced=false;
        redraw();
    }

    private void calibration(){
        advanced=true;
        panelSide=section==2?1:0;
        subTab=0;
        redraw();
    }

    private int ink,soft,base,surface,accent;
    private TextView cameraState,overlayState;
    private void paint(TextView b,boolean selected){
        b.setTextColor(selected?WHITE:ink);
        b.setBackground(shape(selected?accent:surface,16,0));
    }
    private TextView key(int x,int y,int w,String s,Runnable r){
        TextView b=button(x,y,w,84,s,28,r);
        paint(b,false);
        return b;
    }
    private boolean diagnosticLink;
    private long demoUntil,hintUntil=SystemClock.elapsedRealtime()+10000;
    private final ImageView[] beams=new ImageView[2];
    private final TextView[] directions=new TextView[2];
    int carView;
    private int previewSide=1;
    private int asset(String name){return getResources().getIdentifier(name,"drawable",getPackageName());}
    // Match fan artwork in its 250 x 320 design coordinates.
    static boolean inFan(float x,float y,boolean right){
        float dx=249-(right?250-x:x),dy=y-5;
        return dx>=0 && dy*245>=dx*190 && dx*dx+dy*dy<=310*310;
    }
    private void fanTouch(View v,boolean right){
        v.setOnTouchListener(new View.OnTouchListener(){
            boolean armed;
            public boolean onTouch(View view,MotionEvent e){
                int a=e.getActionMasked();
                float x=250*e.getX(0)/Math.max(1,view.getWidth());
                float y=320*e.getY(0)/Math.max(1,view.getHeight());
                if(a==MotionEvent.ACTION_DOWN)armed=true;
                if(a==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||!inFan(x,y,right))armed=false;
                if(a==MotionEvent.ACTION_UP&&armed){armed=false;view.performClick();}
                return true;
            }
        });
    }
    private void pickArea(int side){
        demoUntil=0;selectTestSide(side);navigate(1);
    }
    private void showDirection(int side,boolean blink){
        for(int i=0;i<2;i++){
            boolean lit=side==i+1&&blink;
            if(lit&&beams[i].getVisibility()!=View.VISIBLE){
                beams[i].setAlpha(.35f);beams[i].animate().alpha(1f).setDuration(110).start();
            }
            beams[i].setVisibility(lit?View.VISIBLE:View.INVISIBLE);
            directions[i].setTextColor(lit?(carView==0?0xff603404:ink==WHITE?0xffffb761:0xff974500)
                :ink==WHITE?0xffc0e1ff:0xff1c537e);
        }
    }
    private void illustration(){
        cameraState=overlayState=null;
        if(section==0){
            for(int i=0;i<2;i++){
                int side=i+1;
                String prefix=i==0?"fan_l_":"fan_r_";
                int x=i==0?150:572;
                ImageView area=new ImageView(this);
                beams[i]=new ImageView(this);
                if(carView==0){
                    area.setAlpha(.72f);area.setImageResource(asset(prefix+(ink==WHITE?"night":"day")));
                    beams[i].setImageResource(asset(prefix+"lit"));
                    place(area,x,320,250,320);place(beams[i],x,320,250,320);
                    area.setOnClickListener(v->pickArea(side));
                    fanTouch(area,i==1);
                }
                TextView t=label(carView==0?(i==0?185:607):(i==0?142:650),carView==0?501:594,180,80,i==0?"左后区域":"右后区域",25,ink,true);
                directions[i]=t;t.setGravity(Gravity.CENTER);
                if(carView!=0){t.setFocusable(true);t.setOnClickListener(v->pickArea(side));}
                else {area.setContentDescription(i==0?"左后区域":"右后区域");area.setFocusable(true);}
            }
            if(carView==0){
                ImageView shade=new ImageView(this);
                shade.setImageResource(asset("ground"));
                place(shade,296,112,380,600);
            }
            ImageView car=new ImageView(this);
            if(carView!=0){
                float exposure=carView==1?.94f:1.14f;
                ColorMatrix tone=new ColorMatrix();
                tone.setScale(exposure,exposure,exposure,1f);
                car.setColorFilter(new ColorMatrixColorFilter(tone));
            }
            car.setImageResource(asset(new String[]{"overhead","car","front"}[carView]));
            if(carView==0)place(car,365,143,242,520);else place(car,42,134,890,450);
            car.setContentDescription("切换车辆视角");
            car.setFocusable(true);
            car.setOnClickListener(v->{carView=(carView+1)%3;redraw();});
            int dot=444;
            for(int i=0;i<3;i++){
                int w=carView==i?36:12;
                block(dot,682,w,12,i==carView?accent:surface,6,0);dot+=w+12;
            }
        }else if(section==1){
            block(78,174,816,526,base,24,0);
            label(128,206,700,65,"测试方向",32,ink,true);
            for(int i=1;i<=2;i++){
                int side=i;
                int x=i==1?124:502;
                boolean pick=testSide==i;
                block(x,308,346,216,pick?surface:base,28,pick?accent:surface);
                TextView hit=label(x,308,346,216,i==1?"选左后":"选右后",34,pick?(ink==WHITE?0xffffa167:accent):soft,true);
                hit.setGravity(Gravity.CENTER);
                hit.setFocusable(true);
                hit.setOnClickListener(v->{selectTestSide(side);redraw();});
            }
            key(124,565,350,"悬浮窗设置",()->studio(0));
            key(494,565,354,"手势指南",()->dialogBuilder().setTitle("驻车调节 · 先解锁悬浮窗")
                .setMessage("拖动窗口靠近边缘或中心可吸附。拖四边裁剪，拖角或双指缩放。双击切换尺寸，长按恢复自适应。\n\n画面调节中可对比初始视角 3 秒，每次普通测试可续时一次。全屏后视点底部标签放大单侧。")
                .setPositiveButton("知道了",null).show());
        }else if(section==2){
            block(78,174,816,526,0xff111f33,34,0);
            Display screen=Hardware.findDisplay(this,Hardware.hudDisplay(this));
            Point dim=new Point();if(screen!=null)screen.getRealSize(dim);
            boolean known=dim.x>0&&dim.y>0;
            if(!known){dim.x=1024;dim.y=576;}
            boolean mirror=Hardware.mirrorFor(this,previewSide);
            label(124,202,710,65,(known?dim.x+" × "+dim.y:"未连接 · 示例")+"   /   "+SIDE[previewSide]+(mirror?" · 镜像":""),26,WHITE,true);
            float fit=Math.min(640f/dim.x,305f/dim.y);
            int x=486-Math.round(dim.x*fit/2),y=427-Math.round(dim.y*fit/2);
            block(x,y,Math.round(dim.x*fit),Math.round(dim.y*fit),0xff213652,22,0);
            int mask=store.getInt("avoid_mask",Policy.DEFAULT_MASK);
            int pw=Math.round(dim.x*fit),ph=Math.round(dim.y*fit);
            for(int j=0;j<15;j++)if((mask&(1<<j))!=0)
                block(x+j%5*pw/5,y+j/5*ph/3,Math.max(1,pw/5-1),Math.max(1,ph/3-1),0xff72502b,3,0);
            int[] rect=Policy.hudRect(dim.x,dim.y,Hardware.hudFor(this,previewSide),mirror);
            block(x+Math.round(rect[0]*fit),y+Math.round(rect[1]*fit),Math.round(rect[2]*fit),Math.round(rect[3]*fit),0xff307be0,9,0xff8bcaff);
            paint(key(130,596,337,"预览左侧",()->{previewSide=1;redraw();}),previewSide==1);
            paint(key(500,596,337,"预览右侧",()->{previewSide=2;redraw();}),previewSide==2);
        }
    }
    static boolean useNight(int theme,int uiMode){
        return theme==2 || (theme==0 && (uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
    }

    @Override public void onConfigurationChanged(Configuration config){
        super.onConfigurationChanged(config);
        if(store!=null && store.getInt("theme_mode",0)==0)redraw();
    }

    private void studio(int tab){
        startActivity(new Intent(this,Studio.class).putExtra("tab",tab).putExtra("left",previewSide==1));
    }
    private void setThemeMode(int choice){
        store.edit().putInt("theme_mode",choice).apply();
        if(DisplayService.running!=null)DisplayService.running.refreshTheme();
        redraw();
    }
    @Override android.widget.TextView label(int x,int y,int w,int h,String str,int size,int color,boolean bold){
        boolean fixed=region==0 || (region==LEFT && (section==0 || section==2));
        float boost=fixed?1f:Math.min(1.1f,sx/scale);
        return super.label(x,y,w,h,str,Math.round(size*boost),color,bold);
    }
    // Each region has its own bounds. Keep the vehicle and HUD rulers isotropic.
    private static final int HEADER=1,LEFT=2,RIGHT=3,NOTE=4,NAV=5;
    private int region;
    private float sx,sy,contentX,contentY;
    private void dashboard(){
        float original=scale;
        int dw=stacked?972:1640,dh=stacked?1540:900;
        float uniform=Math.min(usableW/(float)dw,usableH/(float)dh);
        sx=Math.min(usableW/(float)dw,uniform*(stacked?1.68f:1.4f));
        sy=Math.min(usableH/(float)dh,uniform*1.58f);
        contentX=safeLeft+(usableW-dw*sx)/2;
        contentY=safeTop+(usableH-dh*sy)/2;
        scale=uniform;
        region=HEADER;
        try{drawDashboard();}finally{region=0;scale=original;}
    }
    @Override void place(View v,int x,int y,int w,int h){
        if(region==0){super.place(v,x,y,w,h);return;}
        float fx=x,fy=y,fw=w,fh=h;
        boolean proportional=region==LEFT&&(section==0||section==2);
        if(stacked&&region!=SETTINGS_BODY){
            if(region==HEADER){
                if(x>=954)fx=894-w;
                fy=26;
            }else if(region==LEFT)fy+=74;
            else if(region==RIGHT){fx=78+(x-954)*816f/610;fw=w*816f/610;fy+=626;}
            else{
                fx=78+(x-78)*816f/1485;fw=w*816f/1485;fy+=626;
            }
        }
        if(region==NAV)fy+=14;
        float l=fx*sx,t=fy*sy,width=fw*sx,height=fh*sy;
        if(proportional){
            float zoom=Math.min(sx,sy)*(section==0&&carView==0?1.04f:1f);
            l=486*sx+(x-486)*zoom;
            t=(stacked?511:437)*sy+(y-437)*zoom;
            width=w*zoom;height=h*zoom;
        }
        if(region==NAV&&v instanceof ImageView){
            int index=(x-181)/369;
            float center=267+369*index;
            l=(stacked?78+(center-78)*816f/1485:center)*sx-86*scale;
            t=(fy+18)*sy-18*scale;
            width=height=36*scale;
        }
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,Math.round(width)),Math.max(1,Math.round(height)));
        lp.leftMargin=Math.round(contentX+l);lp.topMargin=Math.round(contentY+t);
        page.addView(v,lp);
    }
    int category;
    private static final int SETTINGS_BODY=8;
    private static final String[] GROUPS={"显示与主题","设备与权限","影像与校准","方案与维护"};
    private static final String[] OPTIONS={"hud_dim","hud_plain","fade","sample_frames"};
    private void adjustEdge(int index,int delta){
        if(DisplayService.running!=null||waiting()){info="请先停止显示并关闭悬浮圆球";refresh();return;}
        SharedPreferences.Editor e=store.edit();
        if(index<0){for(String key:Hardware.EDGE)e.remove(key);}
        else e.putInt(Hardware.EDGE[index],clamp(Hardware.offset(this,index)+delta,index==2?0:-64,128));
        e.apply();info="边距已保存，请驻车确认按钮完整可点";
        int oldW=usableW,oldH=usableH;resize();
        if(oldW==usableW&&oldH==usableH)redraw();
    }
    private void edgePage(int x,int y,int w,int gap){
        String[] names={"顶部","底部","左右"};
        label(x+38,y+18,w-76,74,"屏幕边距",36,ink,true);
        for(int i=0;i<3;i++){
            int n=i,t=y+101+i*gap;
            label(x+38,t,w-470,84,names[i]+"   "+Hardware.reserve(this,i,1600)+" px",28,ink,true);
            key(x+w-388,t,160,"− 8",()->adjustEdge(n,-8)).setContentDescription(names[i]+"减少");
            key(x+w-198,t,160,"＋ 8",()->adjustEdge(n,8)).setContentDescription(names[i]+"增加");
        }
        lines(x+38,y+101+3*gap,w-76,94,"按 1600 px 屏高等比换算，系统栏优先。当前可用 "+usableW+" × "+usableH+" px",24,soft,2);
        key(x+38,y+101+4*gap,(w-96)/2,"恢复自动",()->adjustEdge(-1,0));
        key(x+w/2+10,y+101+4*gap,(w-96)/2,"完成",()->{category=3;redraw();});
    }
    private void settingsPage(int theme,String[] names){
        region=SETTINGS_BODY;
        int x=stacked?78:500,w=stacked?816:1064,y=stacked?338:40;
        int gap=stacked?174:110;
        label(78,38,380,80,"设置",44,ink,true);
        for(int i=0;i<4;i++){
            int index=i;
            int left=stacked?78+i%2*416:78,top=stacked?132+i/2*98:153+i*108;
            TextView item=key(left,top,stacked?400:370,GROUPS[i],()->{category=index;redraw();});
            item.setBackground(shape((category==4?3:category)==i?surface:0x00000000,14,0));
            ImageView icon=new ImageView(this);
            icon.setImageResource(asset((ink==WHITE?"setn":"setd")+i));
            place(icon,left+23,top+25,34,34);
            item.setTextColor((category==4?3:category)==i?ink:soft);
        }
        TextView stop=key(stacked?640:78,stacked?32:602,244,"紧急停止",this::emergency);
        stop.setBackground(shape(ink==WHITE?0xff37252d:0xfffcebee,16,0));
        stop.setTextColor(ink==WHITE?RED:0xffac2436);
        block(x,y,w,stacked?968:656,base,32,0);
        if(category==4){edgePage(x,y,w,gap);return;}
        label(x+38,y+18,w-76,74,GROUPS[category],36,ink,true);
        int right=x+w-38;
        if(category==0){
            int width=stacked?160:194;
            label(x+38,y+101,210,84,"界面主题",28,ink,true);
            for(int i=0;i<3;i++){
                int n=i;
                paint(key(right-3*width-24+i*(width+12),y+101,width,names[i],()->setThemeMode(n)),theme==i);
            }
        }
        String[][] titles={{"HUD 夜间柔光","隐藏 HUD 常规标签","悬浮窗控件淡入","重复画面提醒"},
            {"相机权限","中控悬浮窗","车机兼容性","窗口与系统栏","运行诊断"},
            {"大小、边框与收起时间","HUD 位置与大小","车速与导航区域","影像参数与显示方式"},
            {"保存或切换三组配置","导入、导出与本地安装包","调整上下和左右留白","版本  "+appVersion()}};
        String[][] actions={{},{"","","设备检测","屏幕适配诊断","诊断（停止显示）"},
            {"悬浮窗设置","投影校准","标记 HUD 避让区","高级面板"},
            {"方案与安全","备份与更新","屏幕边距","屏幕适配诊断"}};
        Runnable screen=()->dialogBuilder().setTitle("屏幕适配诊断").setMessage(dimensions()+
            "\n基础缩放  "+Math.round(scale*100)+"%\n"+Hardware.screens(this)).setPositiveButton("关闭",null).show();
        Runnable[][] links={{},{this::askCamera,this::overlaySettings,()->studio(1),screen,this::openReport},
            {()->studio(0),()->studio(3),()->studio(5),this::calibration},
            {()->studio(4),()->studio(2),()->{category=4;redraw();},screen}};
        for(int i=0;i<titles[category].length;i++){
            int row=i+(category==0?1:0),top=y+101+gap*row;
            if(row>0)block(x+38,top-(gap-84)/2,w-76,2,surface,0,0);
            String title=titles[category][i];
            if(category==0){
                String pref=OPTIONS[i];
                boolean on=store.getBoolean(pref,false);
                TextView hit=button(x+24,top,w-48,84,"",26,()->{
                    if(DisplayService.running!=null||DisplayService.waiting>=0){
                        info="请先停止显示并关闭悬浮圆球，再修改配置";refresh();return;
                    }
                    store.edit().putBoolean(pref,!on).apply();info="";redraw();
                });
                hit.setBackground(shape(base,18,0));
                hit.setContentDescription(title+(on?"，已开启":"，已关闭"));
                label(x+160,top,w-220,84,title,28,ink,false);
                block(x+38,top+16,94,52,on?0xffdf601a:surface,26,0);
                block(x+(on?86:44),top+22,40,40,WHITE,20,0);
            }else{
                label(x+38,top,w-410,84,title,28,ink,false);
                TextView b=key(right-312,top,312,actions[category][i],links[category][i]);
                if(category==1&&i==0)cameraState=b;
                if(category==1&&i==1)overlayState=b;
            }
        }
    }
    private void drawDashboard(){
        int theme=clamp(store.getInt("theme_mode",0),0,2);
        boolean night=useNight(theme,getResources().getConfiguration().uiMode);
        ink=night?WHITE:0xff19262b;
        soft=night?MUTED:0xff54626a;
        surface=night?0xff293439:0xffe5ebed;
        base=night?0xff1c252a:0xffffffff;
        accent=night?0xff994019:0xffad430e;
        page.setBackgroundColor(night?BG:0xfff2f5f5);
        String[] names={"跟随系统","日间","夜间"};
        if(section==3){
            settingsPage(theme,names);
        }else{
            if(section==1){
                key(338,14,224,"转向演示",()->{
                    if(busy()){info="请先停止显示，再演示转向";return;}
                    navigate(0);
                    demoUntil=SystemClock.elapsedRealtime()+4800;
                    refresh();
                });
            }
            TextView emergency=key(78,14,234,"紧急停止",this::emergency);
            emergency.setBackground(shape(night?0xff37252d:0xfffcebee,24,0));
            emergency.setTextColor(night?RED:0xffac2436);
            region=LEFT;illustration();
            region=RIGHT;
            if(section!=0)block(954,174,610,526,base,22,0);
            if(section==0){
                label(1000,206,520,84,"打灯补盲",54,ink,true);
                mode=lines(1000,304,520,85,"",30,accent,2);
                mode.setOnClickListener(v->{
                    if(!diagnosticLink)return;
                    if(!busy()&&trace.get("failure").isEmpty()){category=1;navigate(3);}
                    else openReport();
                });
                label(1000,393,530,52,"左转看左后，右转看右后",28,soft,false);
                action=key(995,472,528,"",this::toggle);
                secondary=key(995,575,256,"左后影像",()->pickArea(1));
                rightPreview=key(1267,575,256,"右后影像",()->pickArea(2));
            }else{
                String[] titles={"","左右补盲","抬头显示","设备与权限"};
                String[] hints={"","驻车测试 60 秒，可在调节页续时一次。","蓝框为投影，琥珀色为手动避让区。","车机升级后，请重新检查权限和画面。"};
                label(998,202,530,77,titles[section],43,ink,true);
                label(998,283,532,48,hints[section],24,soft,false);
                mode=label(998,337,530,54,"",25,soft,true);
                action=key(995,406,528,"",section==1?this::toggleTestDisplay:section==2?this::toggleHud:this::askCamera);
                secondary=key(995,502,528,section==1?"全屏后视 · 三路":section==2?"选择 HUD 屏幕":"悬浮窗权限",
                    section==1?this::openTeslaScreen:section==2?()->pickHud(false):this::overlaySettings);
                key(995,598,528,section==1?"画面调节":section==2?"投影校准":"诊断（停止显示）",
                    section==1?this::calibration:section==2?()->studio(3):this::openReport);
            }
        }
        region=NOTE;
        liveNote=label(80,707,1480,65,"",25,soft,false);
        String[] tabs={"首页","影像","HUD","设置"};
        region=NAV;
        block(78,775,1485,2,surface,0,0);
        for(int i=0;i<4;i++){
            int index=i;
            TextView nav=key(86+369*i,783,362,tabs[i],()->navigate(index));
            nav.setBackground(shape(0x00000000,14,0));
            nav.setTextColor(i==section?(night?0xffffa167:accent):soft);
            if(i==section)block(204+369*i,858,126,5,0xffed712b,2,0);
            ImageView symbol=new ImageView(this);
            symbol.setImageResource(asset((night?"navn":"navd")+i));
            place(symbol,181+369*i,807,36,36);
        }

        updateDashboard();
    }

    private void updateDashboard(){
        DisplayService svc=DisplayService.running;
        boolean test=svc!=null&&svc.isTestShowing();
        boolean active=busy();
        boolean review=!active&&changedBuild();
        boolean hud=section==2&&Hardware.hudEnabled(this);
        String title,detail;
        switch(section){
            case 1:
                title=test?"关闭测试画面":"开启测试画面";
                detail=test?"测试中 · "+SIDE[svc.side==2?2:1]:"当前选择   /   "+SIDE[testSide];
                break;
            case 2:
                title=hud?"关闭 HUD 投屏":"开启 HUD 投屏";
                int id=Hardware.hudDisplay(this);
                detail=id<=0?"未选择投影屏幕":Hardware.findDisplay(this,id)==null?"副屏未连接 · #"+id:"副屏 #"+id+" · "+(hud?"投屏已启用":"投屏关闭");
                break;
            case 3:
                title=camera?"相机已授权":"获取相机权限";
                detail=overlay.allowed?"悬浮窗已授权":"悬浮窗待授权";
                break;
            default:
                title=active?"停止显示":review?"驻车复核 · 60 秒":"开启打灯联动";
                Playback p=current();
                boolean hasImage=p!=null&&p.auto&&p.hasImage();
                detail=waiting()?"正在启动":test?"手动测试 · "+SIDE[svc.side==2?2:1]:
                    svc!=null&&svc.teslaOpen?"全屏后视":p!=null&&p.auto?
                    (hasImage?"实时画面 · "+SIDE[p.side]:p.signal()):p!=null?"驻车试显":
                    !trace.get("failure").isEmpty()?"异常 · 查看诊断":!camera||target==FLOAT&&!overlay.allowed?"待授权 · 请检查设置":"待机";
                if(p!=null&&p.auto&&p.lamp!=null){
                    if(!p.lamp.safe(false))detail=p.lamp.status();
                    else if(!test&&!hasImage)detail="监听中 · "+detail;
                }
        }
        if(svc!=null&&svc.engine!=null&&svc.engine.lamp!=null&&svc.engine.lamp.reversing&&section<2)
            detail=svc.engine.lamp.status();
        if(test&&section<2)detail+=" · "+svc.remainingTestSeconds()+" 秒";
        if(svc!=null&&svc.reviewUntil>0&&section==0)detail="复核 "+svc.reviewSeconds()+" 秒 · "+detail;
        if(section==0){
            int activeSide=svc!=null&&svc.engine!=null&&svc.engine.auto&&!test&&svc.engine.lamp!=null&&svc.engine.lamp.safe(false)
                ?svc.engine.lamp.logic.decision(SystemClock.elapsedRealtime()):0;
            if(active)demoUntil=0;
            long remaining=demoUntil-SystemClock.elapsedRealtime();
            if(remaining>0){activeSide=remaining>2400?1:2;detail="转向演示 · "+SIDE[activeSide];}
            boolean blink=(SystemClock.elapsedRealtime()/400)%2==0;
            showDirection(activeSide,blink);
            Playback session=current();
            boolean paused=session!=null&&session.lamp!=null&&(!session.lamp.safe(false)||
                (!test&&session.lamp.logic.decision(SystemClock.elapsedRealtime())<0));
            String failure=trace.get("failure");
            boolean warning=paused||(!active&&(!camera||target==FLOAT&&!overlay.allowed||!failure.isEmpty()));
            diagnosticLink=warning&&remaining<=0&&!waiting();
            if(diagnosticLink&&paused)detail="已暂停 · 停止并查看诊断";
            else if(diagnosticLink&&failure.startsWith(CODE[target]+"-L3"))detail="车辆接口不可用 · 查看诊断";
            mode.setFocusable(diagnosticLink);
            mode.setTextColor(warning||test?(ink==WHITE?0xffffbd77:0xff995000):active?(ink==WHITE?SEA:0xff006556):soft);
            detail="●  "+detail;
        }
        if(section!=3){
            text(mode,detail);
            text(action,waiting()?"正在启动":title);
            int fill=section==0&&active?0xffb43b40:accent;
            if(!Integer.valueOf(fill).equals(action.getTag())){
                action.setTag(fill);action.setBackground(shape(fill,16,0));action.setTextColor(WHITE);
            }
            enable(action,!waiting());
            enable(secondary,!waiting());
            if(section==0)enable(rightPreview,!waiting());
        }else if(category==1){
            text(cameraState,camera?"已授权":"获取相机权限");
            text(overlayState,overlay.allowed?"已授权 · 管理":"悬浮窗权限");
            enable(cameraState,!waiting()&&!camera);
            enable(overlayState,!waiting());
        }
        String failure=trace.get("failure");
        if(!test&&info.startsWith("已开启盲区测试画面"))info="";
        String note=!failure.isEmpty()&&!active?failure:!info.isEmpty()?info:
            (camera?"相机已授权":"相机待授权")+"     /     "+(overlay.allowed?"悬浮窗已授权":"悬浮窗待授权");
        if(svc!=null&&svc.engine!=null&&svc.engine.lamp!=null)
            note=svc.engine.lamp.status()+"   /   "+note;
        if(!active&&review)
            note="系统已变化，自动启动已关闭。请先在首页驻车复核，再到设备检测记录版本。";
        if(section==0&&!active&&failure.isEmpty()&&
            !review&&info.isEmpty())
            note=SystemClock.elapsedRealtime()<hintUntil?"点选扇区查看对应侧   ·   轻触车身切换视角":"";
        if(svc!=null&&svc.engine!=null&&svc.engine.repeated())note="画面采样持续重复，可能是静止场景。请核对实时性，异常时紧急停止。";
        if(section==3&&category==0&&!active&&!review&&failure.isEmpty()&&info.isEmpty())
            note="重复画面仅在本地比对，不保存图像。静止场景也可能触发提醒。";
        text(liveNote,note);
    }

    void redraw(){
        if(scale<=0||isDestroyed()||isFinishing())return;
        barTheme(!night(this));
        light=(advanced||tab==REPORT)&&!useNight(store.getInt("theme_mode",0),getResources().getConfiguration().uiMode);
        page.removeAllViews();page.setBackgroundColor(color(BG));
        summary=null;quick=null;panelInfo=null;hudSwitch=null;hudPick=null;hudLeftBtn=null;fabSwitch=null;teslaBtn=null;
        saveDefBtn=null;restoreDefBtn=null;resetInitBtn=null;
        hudTagDec=null;hudTagVal=null;hudTagInc=null;hudTagReset=null;hudFitBtn=null;
        hudScaleDown=null;hudScaleVal=null;hudScaleUp=null;hudScaleBar=null;hudScaleReset=null;sizeResetBtn=null;
        testSwitch=null;testLeftBtn=null;testRightBtn=null;modeSwitch=null;
        setBaseBtn=null;restoreBaseBtn=null;resetBaseBtn=null;
        for(int i=0;i<9;i++)dashReset[i]=null;
        for(int i=0;i<4;i++){hudBars[i]=null;hudVal[i]=null;hudDown[i]=null;hudUp[i]=null;hudReset[i]=null;}
        for(int i=0;i<11;i++){viewBars[i]=null;viewVal[i]=null;viewDown[i]=null;viewUp[i]=null;viewReset[i]=null;}
        if(tab==REPORT){makeReport();return;}
        if(!advanced){dashboard();return;}
        button(46,23,488,74,"‹   返回",26,()->navigate(section));
        screenState=label(616,23,216,74,"",24,SEA,true);screenState.setGravity(Gravity.CENTER);
        cameraButton=button(846,23,246,74,"获取相机权限",25,this::askCamera);
        overlayButton=button(1106,23,224,74,"悬浮权限",25,this::overlaySettings);
        diagnose=button(1344,23,242,74,SHORT[target]+"诊断   ›",26,this::openReport);
        // Narrow left control card (480px) + widened right settings card (1040px) for easier touch adjustment.
        block(46,121,480,625,CARD,27,LINE);block(546,121,1040,625,CARD,27,LINE);
        label(70,140,170,42,"显示位置",28,WHITE,true);
        label(240,142,262,38,"手动选择，失败不切屏",19,MUTED,false).setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        for(int i=0;i<2;i++){int n=i;views[i]=button(70+224*i,194,208,76,NAME[i],26,()->route(n));tone(views[i],target==i?1:0);}
        label(70,286,432,34,"触发与来源   ·   打灯联动  /  8 号实拍",20,MUTED,false);
        activeRule=lines(70,330,432,86,"",23,SEA,2);
        activeRule.setTypeface(Typeface.DEFAULT_BOLD);
        activeRule.setGravity(Gravity.CENTER);
        activeRule.setBackground(shape(0xff142f30,16,0xff27504d));
        block(70,436,432,2,LINE,0,0);
        if(target==DASH)makeDash();else makeCenter();
        status=lines(53,750,1240,63,"",23,SEA,2);status.setOnClickListener(v->openReport());
        watermark(752);
        primary=button(46,817,364,74,"开启打灯联动",27,this::toggle);
        lock=button(426,817,282,74,"",25,this::contextAction);
        saveDefBtn=button(724,817,256,74,"设为默认",25,this::saveAsUserDefault);
        restoreDefBtn=button(996,817,268,74,"恢复默认",25,this::restoreUserDefaults);
        resetInitBtn=button(1280,817,306,74,"恢复初始默认",25,this::restoreInitialDefaults);
        refresh();
    }
    private void makeCenter(){
        label(70,456,200,42,"悬浮窗口大小",25,WHITE,true);
        size=label(270,456,232,42,"",24,SEA,true);size.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        minus=button(70,512,60,76,"−",34,()->adjust(amount()-step()));
        width=slider(136,502,216,96,"调整大小",high()-low(),amount()-low(),n->adjust(n+low()));
        plus=button(358,512,60,76,"＋",32,()->adjust(amount()+step()));
        sizeResetBtn=button(424,512,78,76,"默认",21,()->adjust(uBoxW));
        details=lines(70,598,432,60,"",19,MUTED,2);
        fabSwitch=button(70,666,272,62,"",22,this::toggleFab);
        teslaBtn=button(354,666,148,62,"全屏后视",21,this::openTeslaScreen);
        tone(button(572,137,486,56,"中控调节",25,()->{if(panelSide!=0){panelSide=0;subTab=0;redraw();}}),panelSide==0?1:0);
        tone(button(1074,137,486,56,"HUD 调节",25,()->{if(panelSide!=1){panelSide=1;subTab=0;redraw();}}),panelSide==1?1:0);
        String[] subs=panelSide==0?new String[]{"概览","位置缩放","旋转鱼眼","画面裁切"}:new String[]{"框与标签","位置缩放","旋转鱼眼","画面裁切"};
        for(int i=0;i<4;i++){
            int n=i;
            tone(button(572+250*i,203,238,50,subs[i],22,()->{if(subTab!=n){subTab=n;redraw();}}),subTab==i?1:0);
        }
        makeTestBar(572,263,988,50);
        if(panelSide==0&&subTab==0){
            block(572,325,988,324,0xff0d141e,18,LINE);
            summary=lines(596,344,940,194,"",26,MUTED,5);summary.setGravity(Gravity.CENTER);
            quick=button(826,558,480,68,"",25,()->{if(!busy())openReport();});
        }else if(panelSide==1&&subTab==0){
            makeHudBoxControls(572,325,988,66,58);
        }else{
            makeViewControls(572,325,988,66,58,panelSide==1,subTab);
        }
        makeHudBar(572,663,988,66);
    }
    private void makeTestBar(int x,int y,int w,int h){
        int gap=8,w1=225,w2=118,w3=118,w4=144;
        button(x+640,y,182,h,"对比初始视角",21,()->{
            DisplayService f=DisplayService.running;
            info=f!=null&&f.compareDefault()?"初始视角 · 3 秒后恢复当前参数":"请先开启中控测试，剩余至少 4 秒";
            Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
        });
        button(x+830,y,w-830,h,"续时 60 秒",21,()->{
            DisplayService f=DisplayService.running;
            info=f!=null&&f.extendTest()?"已续时 60 秒":"仅普通驻车测试可续时一次";
            Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
        });
        testSwitch=button(x,y,w1,h,"",22,this::toggleTestDisplay);
        testLeftBtn=button(x+w1+gap,y,w2,h,"◀ 左后",22,()->selectTestSide(1));
        testRightBtn=button(x+w1+w2+gap*2,y,w3,h,"右后 ▶",22,()->selectTestSide(2));
        modeSwitch=button(x+w1+w2+w3+gap*3,y,w4,h,"",22,this::toggleSplitMode);
    }
    private void makeHudBoxControls(int x,int y0,int w,int gap,int h){
        String[] dec={"−","−","◀","▲"},inc={"＋","＋","▶","▼"};
        int barW=w-494;
        for(int i=0;i<4;i++){
            int k=i,y=y0+i*gap;
            label(x,y,120,h,HUD_PARAM[i],23,WHITE,true);
            hudDown[i]=button(x+126,y,64,h,dec[i],25,()->setHudBox(k,hudBox[k]-HUD_STEP[k]));
            hudBars[i]=slider(x+196,y-2,barW,h+4,HUD_PARAM[i],HUD_MAX[i]-HUD_MIN[i],hudBox[i]-HUD_MIN[i],n->setHudBox(k,HUD_MIN[k]+n));
            hudUp[i]=button(x+w-292,y,64,h,inc[i],25,()->setHudBox(k,hudBox[k]+HUD_STEP[k]));
            hudVal[i]=label(x+w-222,y,104,h,"",23,SEA,true);hudVal[i].setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            hudReset[i]=button(x+w-110,y,110,h,"默认",21,()->setHudBox(k,uHudBox[k]));
        }
        int by=y0+4*gap;
        label(x,by,68,h,"标签",22,WHITE,true);
        hudTagDec=button(x+72,by,58,h,"−",26,()->setHudBox(4,hudBox[4]-HUD_STEP[4]));
        hudTagVal=label(x+134,by,76,h,"",22,SEA,true);hudTagVal.setGravity(Gravity.CENTER);
        hudTagInc=button(x+214,by,58,h,"＋",24,()->setHudBox(4,hudBox[4]+HUD_STEP[4]));
        hudTagReset=button(x+280,by,92,h,"默认",20,()->setHudBox(4,uHudBox[4]));
        hudFitBtn=button(x+388,by,388,h,"",22,()->setHudBox(5,hudBox[5]==0?1:0));
        button(x+792,by,w-792,h,"重置 HUD",22,()->{System.arraycopy(uHudBox,0,hudBox,0,uHudBox.length);setHudBox(-1,0);});
    }
    private void makeViewControls(int x,int y0,int w,int gap,int h,boolean isHud,int group){
        panelIsHud=isHud;
        int start=group==1?0:group==2?3:7,end=group==1?3:group==2?7:11;
        boolean hudPos=isHud&&group==1;
        int rg=(group==1&&!hudPos)?gap+16:gap,rh=(group==1&&!hudPos)?h+8:h;
        int barW=w-566;
        int[] initOff=isHud?(testSide==2?hOffR:hOffL):(testSide==2?cOffR:cOffL);
        for(int i=start;i<end;i++){
            int k=i,y=y0+(i-start)*rg;
            label(x,y,120,rh,VIEW_PARAM[i],23,WHITE,true);
            viewDown[i]=button(x+126,y,64,rh,"−",27,()->stepViewParam(isHud,k,-VIEW_STEP[k]));
            viewBars[i]=slider(x+196,y-2,barW,rh+4,VIEW_PARAM[i],(VIEW_OFF_MAX[i]*2)/VIEW_STEP[i],
                (initOff[i]+VIEW_OFF_MAX[i])/VIEW_STEP[i],n->slideViewParam(isHud,k,n*VIEW_STEP[k]-VIEW_OFF_MAX[k]));
            viewUp[i]=button(x+w-364,y,64,rh,"＋",25,()->stepViewParam(isHud,k,VIEW_STEP[k]));
            viewVal[i]=label(x+w-294,y,182,rh,"",21,SEA,true);viewVal[i].setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            viewReset[i]=button(x+w-104,y,104,rh,"默认",20,()->resetSingleViewParam(isHud,k));
        }
        if(hudPos){
            int sy=y0+3*rg;
            label(x,sy,120,rh,HUD_PARAM[6],23,WHITE,true);
            hudScaleDown=button(x+126,sy,64,rh,"−",27,()->setHudBox(6,hudBox[6]-HUD_STEP[6]));
            hudScaleBar=slider(x+196,sy-2,barW,rh+4,HUD_PARAM[6],(HUD_MAX[6]-HUD_MIN[6])/HUD_STEP[6],
                (hudBox[6]-HUD_MIN[6])/HUD_STEP[6],n->setHudBox(6,HUD_MIN[6]+n*HUD_STEP[6]));
            hudScaleUp=button(x+w-364,sy,64,rh,"＋",25,()->setHudBox(6,hudBox[6]+HUD_STEP[6]));
            hudScaleVal=label(x+w-294,sy,182,rh,"",21,SEA,true);hudScaleVal.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            hudScaleReset=button(x+w-104,sy,104,rh,"默认",20,()->setHudBox(6,uHudBox[6]));
        }
        int by=y0+4*gap;
        panelInfo=lines(x,by,w-536,h,"",19,MUTED,2);
        setBaseBtn=button(x+w-524,by,166,h,"设为基线",22,()->commitChannelBaseline(isHud));
        restoreBaseBtn=button(x+w-346,by,166,h,"恢复基线",22,()->restoreChannelBaseline(isHud));
        resetBaseBtn=button(x+w-168,by,168,h,"重置基线",22,this::resetUnifiedBaseline);
    }
    private void makeHudBar(int x,int y,int w,int h){
        if(w>600){
            int gap=14,w1=310,w2=410,w3=w-gap*2-w1-w2;
            hudSwitch=button(x,y,w1,h,"",23,this::toggleHud);
            hudLeftBtn=button(x+w1+gap,y,w2,h,"",19,this::toggleHudLeftMirror);
            hudLeftBtn.setSingleLine(false);hudLeftBtn.setMaxLines(2);hudLeftBtn.setLineSpacing(0,1.02f);
            hudPick=button(x+w1+w2+gap*2,y,w3,h,"",23,()->pickHud(false));
        }else{
            int gap=12,w1=Math.round((w-gap)*.54f),w2=w-gap-w1;
            hudSwitch=button(x,y,w1,h,"",21,this::toggleHud);
            hudPick=button(x+w1+gap,y,w2,h,"",21,()->pickHud(false));
        }
    }
    private void makeDash(){
        tone(button(572,137,320,56,"布局",25,()->{if(dashTab!=0){dashTab=0;redraw();}}),dashTab==0?1:0);
        tone(button(906,137,320,56,"取景",25,()->{if(dashTab!=1){dashTab=1;redraw();}}),dashTab==1?1:0);
        tone(button(1240,137,320,56,"HUD 调节",25,()->{if(dashTab!=2){dashTab=2;subTab=0;redraw();}}),dashTab==2?1:0);
        if(dashTab==2){
            String[] subs={"框与标签","位置缩放","旋转鱼眼","画面裁切"};
            for(int i=0;i<4;i++){
                int n=i;
                tone(button(572+250*i,203,238,50,subs[i],22,()->{if(subTab!=n){subTab=n;redraw();}}),subTab==i?1:0);
            }
            makeTestBar(572,263,988,50);
            if(subTab==0)makeHudBoxControls(572,325,988,66,58);
            else makeViewControls(572,325,988,66,58,true,subTab);
            lines(572,663,564,66,"开启「测试画面」无需打灯即可直调；校准左右摄像头后点「设为基线」，中控与 HUD 各自保留独立偏移。",20,MUTED,2);
            hudLeftBtn=button(1150,663,410,66,"",19,this::toggleHudLeftMirror);
            hudLeftBtn.setSingleLine(false);hudLeftBtn.setMaxLines(2);hudLeftBtn.setLineSpacing(0,1.02f);
        }else{
            boolean c=dashTab==1;
            for(int i=c?4:0;i<(c?9:4);i++){
                int k=i,y=216+(i-(c?4:0))*96;
                label(572,y,128,78,PARAM[i],25,WHITE,true);
                down[i]=button(706,y,68,78,"−",34,()->setDash(k,dash[k]-STEP[k]));
                bars[i]=slider(780,y-3,474,84,PARAM[i],(MAX[i]-MIN[i])/STEP[i],(dash[i]-MIN[i])/STEP[i],n->setDash(k,MIN[k]+STEP[k]*n));
                up[i]=button(1260,y,68,78,"＋",32,()->setDash(k,dash[k]+STEP[k]));
                measure[i]=label(1334,y,116,78,"",24,WHITE,true);measure[i].setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
                dashReset[i]=button(1458,y,102,78,"默认",22,()->setDash(k,uDash[k]));
            }
            if(!c)lines(576,616,980,90,"设置自动保存。仪表画面限于中间区域，移动到边缘时会相应收窄。",23,MUTED,3);
        }
        summary=label(70,456,432,46,"",24,SEA,true);
        details=lines(70,508,432,118,"",20,MUTED,4);
        makeHudBar(70,642,432,78);
    }
    private void setHudBox(int k,int value){
        if(k>=0)Policy.setHud(hudBox,k,value);
        Hardware.saveHudBox(this,hudBox);
        DisplayService f=DisplayService.running;if(f!=null)f.syncHud();
        refresh();
    }
    private void stepViewParam(boolean isHud,int k,int delta){
        int[] bL=isHud?hBaseL:cBaseL,bR=isHud?hBaseR:cBaseR;
        int[] oL=isHud?hOffL:cOffL,oR=isHud?hOffR:cOffR;
        if(splitMode){
            if(testSide==2)applySplitOffset(bR,oR,k,oR[k]+delta);
            else applySplitOffset(bL,oL,k,oL[k]+delta);
        }else{
            applySyncDelta(bL,oL,bR,oR,k,delta);
        }
        persistChannel(isHud);
    }
    private void slideViewParam(boolean isHud,int k,int targetOff){
        int[] bL=isHud?hBaseL:cBaseL,bR=isHud?hBaseR:cBaseR;
        int[] oL=isHud?hOffL:cOffL,oR=isHud?hOffR:cOffR;
        if(splitMode){
            if(testSide==2)applySplitOffset(bR,oR,k,targetOff);
            else applySplitOffset(bL,oL,k,targetOff);
        }else{
            int ref=testSide==2?oR[k]:oL[k];
            applySyncDelta(bL,oL,bR,oR,k,targetOff-ref);
        }
        persistChannel(isHud);
    }
    private void resetSingleViewParam(boolean isHud,int k){
        int[] bL=isHud?hBaseL:cBaseL,bR=isHud?hBaseR:cBaseR;
        int[] oL=isHud?hOffL:cOffL,oR=isHud?hOffR:cOffR;
        int[] uBL=isHud?uHBaseL:uCBaseL,uBR=isHud?uHBaseR:uCBaseR;
        int[] uOL=isHud?uHOffL:uCOffL,uOR=isHud?uHOffR:uCOffR;
        if(splitMode){
            if(testSide==2){bR[k]=uBR[k];oR[k]=uOR[k];}
            else{bL[k]=uBL[k];oL[k]=uOL[k];}
            info=VIEW_PARAM[k]+"（"+SIDE[testSide]+"）已恢复为"+(hasUserDef?"我的默认值":"初始默认值");
        }else{
            bL[k]=uBL[k];oL[k]=uOL[k];bR[k]=uBR[k];oR[k]=uOR[k];
            info=VIEW_PARAM[k]+" 已恢复为"+(hasUserDef?"我的默认值":"初始默认值");
        }
        persistChannel(isHud);
    }
    private void persistChannel(boolean isHud){
        if(isHud){
            Hardware.saveHudCal(this,hBaseL,hBaseR,hOffL,hOffR);
            DisplayService f=DisplayService.running;if(f!=null)f.syncHud();
        }else{
            Hardware.saveCenterCal(this,cBaseL,cBaseR,cOffL,cOffR);
            DisplayService f=DisplayService.running;if(f!=null)f.sync(false);
        }
        refresh();
    }
    private void commitChannelBaseline(boolean isHud){
        int[] bL=isHud?hBaseL:cBaseL,bR=isHud?hBaseR:cBaseR;
        int[] oL=isHud?hOffL:cOffL,oR=isHud?hOffR:cOffR;
        if(!baselineReady){
            int[] effL=effectiveAll(bL,oL),effR=effectiveAll(bR,oR);
            System.arraycopy(effL,0,cBaseL,0,effL.length);System.arraycopy(effR,0,cBaseR,0,effR.length);
            System.arraycopy(effL,0,hBaseL,0,effL.length);System.arraycopy(effR,0,hBaseR,0,effR.length);
            clearOffsets(cOffL,cOffR);clearOffsets(hOffL,hOffR);
            baselineReady=true;Hardware.setBaselineReady(this,true);
            Hardware.saveCenterCal(this,cBaseL,cBaseR,cOffL,cOffR);
            Hardware.saveHudCal(this,hBaseL,hBaseR,hOffL,hOffR);
            DisplayService f=DisplayService.running;
            if(f!=null){f.sync(false);f.syncHud();}
            info="已设为中控与 HUD 统一基线（偏移已归零），现在可分别独立调节偏移";
        }else{
            commitBaseline(bL,oL,bR,oR);
            persistChannel(isHud);
            info=(isHud?"HUD":"中控")+"当前左右参数已设为新基线，偏移已归零";
        }
        Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
        refresh();
    }
    private void restoreChannelBaseline(boolean isHud){
        if(isHud)clearOffsets(hOffL,hOffR);
        else clearOffsets(cOffL,cOffR);
        persistChannel(isHud);
        info=(isHud?"HUD":"中控")+"偏移已清零，已恢复至基线画面";
        refresh();
    }
    private void resetUnifiedBaseline(){
        System.arraycopy(BASE_VIEW_DEFAULT,0,cBaseL,0,BASE_VIEW_DEFAULT.length);
        System.arraycopy(BASE_VIEW_DEFAULT,0,cBaseR,0,BASE_VIEW_DEFAULT.length);
        System.arraycopy(BASE_VIEW_DEFAULT,0,hBaseL,0,BASE_VIEW_DEFAULT.length);
        System.arraycopy(BASE_VIEW_DEFAULT,0,hBaseR,0,BASE_VIEW_DEFAULT.length);
        clearOffsets(cOffL,cOffR);clearOffsets(hOffL,hOffR);
        baselineReady=false;Hardware.setBaselineReady(this,false);
        Hardware.saveCenterCal(this,cBaseL,cBaseR,cOffL,cOffR);
        Hardware.saveHudCal(this,hBaseL,hBaseR,hOffL,hOffR);
        DisplayService f=DisplayService.running;
        if(f!=null){f.sync(false);f.syncHud();}
        info="已恢复初始统一基准（中控与 HUD 一致，偏移已归零）";
        refresh();
    }
    private void toggleSplitMode(){
        splitMode=!splitMode;Hardware.setSplitMode(this,splitMode);
        info=splitMode?"已切换为拆分模式：左右偏移独立调节（补偿镜头安装差异）":"已切换为同步锁定模式：左右偏移同步增减（保持两者相对关系）";
        refresh();
    }
    private void selectTestSide(int s){
        testSide=s==2?2:1;
        previewSide=testSide;
        DisplayService f=DisplayService.running;
        if(f!=null&&f.isTestShowing())f.setTestDisplay(true,testSide);
        info="当前调试侧："+SIDE[testSide]+(splitMode?"（拆分模式：仅调该侧）":"（同步锁定：左右联动）");
        refresh();
    }
    private void toggleTestDisplay(){
        if(!live||tab!=HOME||waiting())return;
        DisplayService f=DisplayService.running;
        if(f!=null){
            if(f.fabOnly&&!camera){pendingCamera=true;pendingTest=true;askCamera();return;}
            boolean nextOn=!f.isTestShowing();
            f.setTestDisplay(nextOn,testSide);
            info=nextOn?("已开启盲区测试画面 · "+SIDE[testSide]+"（初始 60 秒）"):
                (DisplayService.running!=null&&!DisplayService.running.fabOnly?"已关闭测试画面，恢复打灯监听":"已关闭盲区测试画面");
            refresh();return;
        }
        reload();info="";
        trace.begin(false,true,testSide);
        if(!camera){pendingCamera=true;pendingTest=true;askCamera();return;}
        if(target==FLOAT){
            trace.put("screen","主屏 #0   ·   TYPE_APPLICATION_OVERLAY 2038");
            trace.put("flow",overlay.report()+"    UID "+android.os.Process.myUid()+"\n"+
                "SYSTEM_ALERT_WINDOW    "+Hardware.permission(this,Hardware.SAW)+"\n"+
                "INTERNAL_SYSTEM_WINDOW（未申请）    "+Hardware.permission(this,Hardware.ISW));
            if(!overlay.allowed){
                trace.error("A1","悬浮检查未通过 · "+overlay.report());refresh();return;
            }
            launch(0,true);
            info="已开启盲区测试画面 · "+SIDE[testSide]+"（初始 60 秒）";
        }else if(target==DASH){
            pick(true,true);
        }
        refresh();
    }
    private void toggleHud(){
        if(changedBuild()){info="系统变化，先在设备检测复核，再选择投影屏幕";studio(1);return;}
        if(Hardware.hudEnabled(this)){
            Hardware.setHudEnabled(this,false);
            info="HUD 投屏已关闭";
            DisplayService f=DisplayService.running;if(f!=null)f.refreshHud();
            refresh();return;
        }
        int id=Hardware.hudDisplay(this);
        Display d=Hardware.findDisplay(this,id);
        if(id>0&&d!=null&&!Hardware.matches(d)){
            Hardware.setHudEnabled(this,true);
            info="HUD 右侧投屏已开启 · 屏 #"+id+" · "+Hardware.hudBoxInfo(this,d);
            DisplayService f=DisplayService.running;if(f!=null)f.refreshHud();
            refresh();return;
        }
        pickHud(true);
    }
    private void toggleHudLeftMirror(){
        if(Hardware.split(this)){studio(3);return;}
        boolean next=!Hardware.hudLeftMirror(this);
        Hardware.setHudLeftMirror(this,next);
        info=next?"已开启左转 HUD 左侧对称（HUD覆盖不完美）：左转向按当前 HUD 位置沿中线对称显示在左侧":"已关闭左转对称：左右转向均显示在当前 HUD 位置";
        DisplayService f=DisplayService.running;if(f!=null)f.syncHud();
        refresh();
    }
    private void toggleFab(){
        if(!live||tab!=HOME||waiting())return;
        reload();info="";
        boolean next=!Hardware.fabEnabled(this);
        if(next){
            if(!overlay.allowed){
                trace.error("A1","悬浮检查未通过 · "+overlay.report());refresh();return;
            }
            Hardware.setFabEnabled(this,true);
            DisplayService f=DisplayService.running;
            if(f!=null&&f.target==FLOAT)f.refreshFab();
            else if(f==null)launchSpecial(true,false);
            info="悬浮圆球已开启：单击弹出全屏后视+双侧补盲，双击解锁/固定";
        }else{
            Hardware.setFabEnabled(this,false);
            DisplayService f=DisplayService.running;if(f!=null)f.refreshFab();
            info="悬浮圆球已关闭";
        }
        refresh();
    }
    private void openTeslaScreen(){
        if(!live||tab!=HOME||waiting())return;
        reload();info="";
        if(!camera){pendingCamera=true;pendingTesla=true;askCamera();return;}
        DisplayService f=DisplayService.running;
        if(f!=null&&f.target==FLOAT){
            f.openTesla();
        }else{
            if(f!=null)f.stop("切换至全屏后视");
            try{
                startActivity(new Intent(this,RearActivity.class).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION));
            }catch(RuntimeException ex){
                trace.error("W2","全屏后视 · "+Hardware.explain(ex));refresh();return;
            }
        }
        info="已打开三视角后视界面（点左上关闭直返桌面，点车机底栏主页键亦可随时退出）";
        refresh();
    }
    private void pickHud(boolean enableAfter){
        try{
            ArrayList<Display> list=Hardware.secondaryDisplays(this);
            if(list.isEmpty()){
                info="未发现副屏，无法开启 HUD 投屏";
                Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
                refresh();return;
            }
            int current=Hardware.hudDisplay(this);
            String[] entries=new String[list.size()];
            for(int i=0;i<list.size();i++){
                Display d=list.get(i);
                entries[i]=(d.getDisplayId()==current?"✓   ":"")+Hardware.detail(d)+(Hardware.matches(d)?"  (仪表)":"");
            }
            dialogBuilder().setTitle("选择 HUD 副屏（点「HUD 调节」可独立微调宽/高/标签/鱼眼/裁切）").setItems(entries,(dlg,idx)->{
                Display d=list.get(idx);
                if(Hardware.matches(d)){info="不可将仪表设为 HUD";refresh();return;}
                boolean keepOn=Hardware.hudEnabled(this);
                Hardware.setHudDisplay(this,d.getDisplayId());
                if(enableAfter||keepOn)Hardware.setHudEnabled(this,true);
                info="HUD 目标 "+Hardware.detail(d)+" · "+Hardware.hudBoxInfo(this,d);
                DisplayService f=DisplayService.running;if(f!=null)f.refreshHud();
                refresh();
            }).setNegativeButton("取消",null).show();
        }catch(RuntimeException ex){info="读取副屏失败 · "+Hardware.explain(ex);refresh();}
    }
    private void setDash(int k,int value){
        if(k>=0)Policy.set(dash,k,value);
        Hardware.save(this,dash);sync();refresh();
    }
    int low(){return box().propLow();}
    int high(){return box().propHigh();}
    int step(){return Math.max(8,box().sw/50);}
    int amount(){return box().width;}
    private void adjust(int value){
        if(target==FLOAT){box().size(value);sync();}
        refresh();
    }
    private void sync(){
        if(target==FLOAT)Hardware.save(this,box());
        DisplayService f=DisplayService.running;if(f!=null&&f.target==target)f.sync(true);
    }
    private void contextAction(){
        if(target==DASH){pick(false);return;}
        Box b=box();b.locked=!b.locked;sync();refresh();
    }
    private void saveAsUserDefault(){
        Hardware.saveUserDefaults(this,box(),dash,hudBox,baselineReady,cBaseL,cBaseR,cOffL,cOffR,hBaseL,hBaseR,hOffL,hOffR);
        reloadUserDefaults();
        info="已将当前全部参数设为我的默认值（恢复默认与单行「默认」均回到此处）";
        Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
        refresh();
    }
    private void applyAllDefaults(boolean initial){
        boolean keepLock=box().locked;
        if(initial){
            dash=DEFAULT.clone();
            hudBox=HUD_DEFAULT.clone();
            baselineReady=false;
            cBaseL=BASE_VIEW_DEFAULT.clone();cBaseR=BASE_VIEW_DEFAULT.clone();
            hBaseL=BASE_VIEW_DEFAULT.clone();hBaseR=BASE_VIEW_DEFAULT.clone();
            cOffL=new int[VIEW_DEFAULT.length];cOffR=new int[VIEW_DEFAULT.length];
            hOffL=new int[VIEW_DEFAULT.length];hOffR=new int[VIEW_DEFAULT.length];
            Box b=box();b.reset();b.locked=keepLock;saved=b;
            info="已恢复全部初始默认值"+(hasUserDef?"（已保存的我的默认仍保留）":"");
        }else{
            dash=uDash.clone();
            hudBox=uHudBox.clone();
            baselineReady=Hardware.userBaselineReady(this);
            cBaseL=uCBaseL.clone();cBaseR=uCBaseR.clone();cOffL=uCOffL.clone();cOffR=uCOffR.clone();
            hBaseL=uHBaseL.clone();hBaseR=uHBaseR.clone();hOffL=uHOffL.clone();hOffR=uHOffR.clone();
            Box b=Hardware.userBox(this,keepLock);saved=b;
            DisplayService f=DisplayService.running;if(f!=null&&f.target==FLOAT)f.box=b;
            info=hasUserDef?"已恢复为你保存的默认值":"尚未自定义默认，已恢复至初始默认值";
        }
        Hardware.save(this,dash);
        Hardware.restoreSplit(this,initial);
        Hardware.saveHudBox(this,hudBox);
        Hardware.setHudLeftMirror(this,initial?false:Hardware.userHudLeftMirror(this));
        Hardware.setBaselineReady(this,baselineReady);
        Hardware.saveCenterCal(this,cBaseL,cBaseR,cOffL,cOffR);
        Hardware.saveHudCal(this,hBaseL,hBaseR,hOffL,hOffR);
        Hardware.save(this,saved);
        DisplayService f=DisplayService.running;
        if(f!=null){f.sync(true);f.syncHud();}
        Toast.makeText(this,info,Toast.LENGTH_SHORT).show();
        refresh();
    }
    private void restoreUserDefaults(){applyAllDefaults(false);}
    private void restoreInitialDefaults(){applyAllDefaults(true);}
    private void refresh(){
        if(tab!=HOME)return;
        if(!advanced){if(liveNote!=null)updateDashboard();return;}
        if(primary==null)return;
        Playback play=current();DisplayService runSvc=DisplayService.running;
        boolean teslaOn=runSvc!=null&&runSvc.teslaOpen,fabStandby=runSvc!=null&&runSvc.fabOnly&&!teslaOn;
        boolean active=play!=null||teslaOn,wait=waiting(),busy=wait||active,blocked=target==FLOAT&&!overlay.allowed;
        String failure=trace.get("failure");
        boolean problem=!failure.isEmpty()&&!busy;
        for(TextView v:views)enable(v,!wait);
        text(cameraButton,camera?"相机已授权  ✓":"获取相机权限");tone(cameraButton,camera?4:1);
        text(overlayButton,overlay.allowed?"悬浮已授权  ✓":"悬浮权限");tone(overlayButton,overlay.allowed?4:0);
        text(diagnose,SHORT[target]+"诊断  "+(problem?"！":"›"));tone(diagnose,problem?3:4);enable(diagnose,!wait);
        boolean testOn=runSvc!=null&&runSvc.isTestShowing();
        boolean testStand=runSvc!=null&&runSvc.testMode;
        text(screenState,wait?"正在启动":teslaOn?"●  全屏后视":testStand?"●  测试中":play!=null?(runSvc!=null&&runSvc.testOverride?"●  联动(测试)":"●  联动中"):fabStandby?"●  圆球待命":problem?"查看诊断":blocked?"悬浮未授权":!camera?"相机待授权":"准备就绪");
        screenState.setTextColor(color(problem?RED:!busy&&(blocked||!camera)?HOT:SEA));
        text(activeRule,teslaOn?"全屏流媒体后视  /  下方双侧补盲":play!=null?play.signal():"左灯看左后  /  右灯看右后\n双闪自动隐藏");
        if(target==DASH){
            text(summary,dash[0]+" × "+dash[1]+" px   /   放大 "+dash[4]+"%");
            text(details,problem?"仪表显示遇到问题，点「仪表诊断」拍照。":"只向所选仪表输出。打灯看对应侧，关灯约 0.8 秒后收起。切回后台继续监听。");
            if(dashTab<2){
                boolean c=dashTab==1;
                for(int i=c?4:0;i<(c?9:4);i++){
                    text(measure[i],value(dash,i));enable(down[i],dash[i]>MIN[i]);enable(up[i],dash[i]<MAX[i]);
                    if(dashReset[i]!=null)enable(dashReset[i],dash[i]!=uDash[i]);
                    if(!bars[i].isPressed())bars[i].setProgress((dash[i]-MIN[i])/STEP[i]);
                }
            }
        }else{
            if(quick!=null){
                quick.setVisibility(busy?View.GONE:View.VISIBLE);
                text(quick,"查看悬浮诊断   ›");tone(quick,problem?3:4);
            }
            if(summary!=null){
                String s=teslaOn?"全屏流媒体后视 + 双侧补盲运行中\n点画面左上「✕ 关闭」即可返回桌面":
                    play!=null?play.signal()+"\n"+play.state:wait?"正在准备":problem?failure:
                    blocked?"未检测到中控悬浮授权\n可点上方「悬浮权限」核对":
                    box().locked?"已固定在屏幕（圆角 · 100% 不透明 · 隐藏按钮防误触）\n只显示打灯侧画面，点下方「解锁调整」可修改":
                    "单指移位 · 拖四边裁剪 · 四角/双指等比缩放\n双击切换小中大 · 长按恢复自适应 · 点「固定」锁定";
                text(summary,s);summary.setTextColor(color(problem?RED:MUTED));
            }
            text(details,box().summary()+"\n◀ 左后在左上角，右后 ▶ 在右上角 · 100% 不透明");
            text(size,box().measure());
            if(!width.isPressed()){width.setMax(high()-low());width.setProgress(amount()-low());}
            boolean adjust=!box().locked;
            width.setEnabled(adjust);enable(minus,adjust&&amount()>low());enable(plus,adjust&&amount()<high());
            if(sizeResetBtn!=null)enable(sizeResetBtn,adjust&&amount()!=uBoxW);
        }
        if(hudTagVal!=null){
            for(int i=0;i<4;i++){
                text(hudVal[i],hudBox[i]+"%");
                enable(hudDown[i],hudBox[i]>HUD_MIN[i]);enable(hudUp[i],hudBox[i]<HUD_MAX[i]);
                if(hudReset[i]!=null)enable(hudReset[i],hudBox[i]!=uHudBox[i]);
                if(!hudBars[i].isPressed())hudBars[i].setProgress(hudBox[i]-HUD_MIN[i]);
            }
            text(hudTagVal,hudBox[4]+"%");
            enable(hudTagDec,hudBox[4]>HUD_MIN[4]);enable(hudTagInc,hudBox[4]<HUD_MAX[4]);
            if(hudTagReset!=null)enable(hudTagReset,hudBox[4]!=uHudBox[4]);
            text(hudFitBtn,"适配："+HUD_FIT_NAME[hudBox[5]]);tone(hudFitBtn,hudBox[5]==1?1:4);
        }
        if(testSwitch!=null){
            text(testSwitch,testOn?"测试画面：开 "+runSvc.remainingTestSeconds()+" 秒":"测试画面：关");tone(testSwitch,testOn?4:0);enable(testSwitch,!wait);
            tone(testLeftBtn,testSide==1?1:0);enable(testLeftBtn,!wait);
            tone(testRightBtn,testSide==2?1:0);enable(testRightBtn,!wait);
            text(modeSwitch,splitMode?"拆分模式":"同步锁定");tone(modeSwitch,splitMode?1:4);
        }
        if(panelInfo!=null){
            int[] bL=panelIsHud?hBaseL:cBaseL,bR=panelIsHud?hBaseR:cBaseR;
            int[] oL=panelIsHud?hOffL:cOffL,oR=panelIsHud?hOffR:cOffR;
            for(int i=0;i<11;i++)if(viewBars[i]!=null){
                text(viewVal[i],offsetReadout(bL,oL,bR,oR,i,splitMode,testSide));
                int curOff,loStep,hiStep;
                if(splitMode){
                    int[] b=testSide==2?bR:bL,o=testSide==2?oR:oL;
                    int[] lim=splitOffsetBounds(b,i);
                    curOff=o[i];loStep=lim[0]-curOff;hiStep=lim[1]-curOff;
                }else{
                    int[] dLim=syncDeltaBounds(bL,oL,bR,oR,i);
                    curOff=testSide==2?oR[i]:oL[i];loStep=dLim[0];hiStep=dLim[1];
                }
                enable(viewDown[i],loStep<0);enable(viewUp[i],hiStep>0);
                if(viewReset[i]!=null){
                    int[] uBL=panelIsHud?uHBaseL:uCBaseL,uBR=panelIsHud?uHBaseR:uCBaseR;
                    int[] uOL=panelIsHud?uHOffL:uCOffL,uOR=panelIsHud?uHOffR:uCOffR;
                    boolean rowChanged=splitMode?
                        (testSide==2?(bR[i]!=uBR[i]||oR[i]!=uOR[i]):(bL[i]!=uBL[i]||oL[i]!=uOL[i])):
                        (bL[i]!=uBL[i]||oL[i]!=uOL[i]||bR[i]!=uBR[i]||oR[i]!=uOR[i]);
                    enable(viewReset[i],rowChanged);
                }
                if(!viewBars[i].isPressed())viewBars[i].setProgress((curOff+VIEW_OFF_MAX[i])/VIEW_STEP[i]);
            }
            if(hudScaleVal!=null){
                text(hudScaleVal,hudBox[6]+"%");
                enable(hudScaleDown,hudBox[6]>HUD_MIN[6]);enable(hudScaleUp,hudBox[6]<HUD_MAX[6]);
                if(hudScaleReset!=null)enable(hudScaleReset,hudBox[6]!=uHudBox[6]);
                if(!hudScaleBar.isPressed())hudScaleBar.setProgress((hudBox[6]-HUD_MIN[6])/HUD_STEP[6]);
            }
            boolean dirty=hasOffset(oL,oR);
            if(setBaseBtn!=null)tone(setBaseBtn,(!baselineReady||dirty)?1:0);
            if(restoreBaseBtn!=null){tone(restoreBaseBtn,dirty?4:0);enable(restoreBaseBtn,dirty);}
            String modeTag=splitMode?("拆分调"+SIDE[testSide]):"同步锁定";
            if(panelIsHud){
                int hid=Hardware.hudDisplay(this);Display hd=Hardware.findDisplay(this,hid);
                int cw=1024,ch=576;
                if(hd!=null){Point p=new Point();hd.getRealSize(p);if(p.x>0&&p.y>0){cw=p.x;ch=p.y;}}
                boolean mirrorL=Hardware.mirrorFor(this,testSide);
                int[] hr=Policy.hudRect(cw,ch,Hardware.hudFor(this,testSide),mirrorL);
                text(panelInfo,(baselineReady?"已设基线 · HUD独立偏移":"初始统一 · 校准后设基线")+"\nHUD "+(mirrorL?"左对称 ":"")+hr[2]+"×"+hr[3]+" @"+hr[0]+","+hr[1]+" ("+Hardware.hudFor(this,testSide)[6]+"%) · "+modeTag);
            }else{
                text(panelInfo,(baselineReady?"已设基线 · 中控独立偏移":"初始统一 · 校准后设基线")+"\n"+modeTag+" · 界面展示相对偏移量");
            }
        }
        String msg=teslaOn?"全屏流媒体后视 + 双侧补盲运行中   ·   点左上「✕ 关闭」返回桌面":
          play!=null?NAME[target]+"   /   "+play.state+"    ·    打开诊断将结束本次显示":wait?"正在启动":
          problem?failure:!info.isEmpty()?info:blocked?("中控悬浮未授权   ·   "+overlay.report()):target==DASH?"仅在仪表显示   ·   无需中控悬浮权限":
          "仅在中控悬浮   ·   "+(box().locked?"已固定在屏幕（100% 不透明防误触）":"可直接拖动缩放，点固定锁定位置");
        text(status,msg);status.setTextColor(color(problem?RED:blocked&&!busy?HOT:SEA));
        text(primary,teslaOn?"关闭全屏":testStand?"停止测试":play!=null?"停止联动":wait?"正在启动":!camera?"获取相机权限":"开启打灯联动");
        tone(primary,active?3:2);enable(primary,!wait);
        text(lock,target==DASH?"选择仪表屏":box().locked?"解锁调整":"锁定位置");
        tone(lock,target==FLOAT&&box().locked?4:0);enable(lock,!wait&&!(target==DASH&&active));
        if(saveDefBtn!=null){tone(saveDefBtn,hasUserDef?4:1);enable(saveDefBtn,!wait);}
        if(restoreDefBtn!=null){tone(restoreDefBtn,hasUserDef?4:0);enable(restoreDefBtn,!wait);}
        if(resetInitBtn!=null)enable(resetInitBtn,!wait);
        if(hudSwitch!=null){
            boolean hudOn=Hardware.hudEnabled(this);int hudId=Hardware.hudDisplay(this);
            text(hudSwitch,hudOn?"HUD 投屏：开  ✓":"HUD 投屏：关");tone(hudSwitch,hudOn?4:0);enable(hudSwitch,!wait);
            text(hudPick,hudId>0?"HUD 屏 #"+hudId:"选 HUD 屏");tone(hudPick,hudId>0&&hudOn?1:0);enable(hudPick,!wait);
        }
        if(hudLeftBtn!=null){
            boolean leftM=Hardware.hudLeftMirror(this);
            text(hudLeftBtn,Hardware.split(this)?"左右独立 · 校准\n滑杆调右侧位置":leftM?"左转对称左显：开  ✓\n（HUD覆盖不完美）":"左转对称左显：关\n（HUD覆盖不完美）");
            tone(hudLeftBtn,leftM?1:0);enable(hudLeftBtn,!wait);
        }
        if(fabSwitch!=null){
            boolean fabOn=Hardware.fabEnabled(this);
            text(fabSwitch,fabOn?"悬浮圆球：开  ✓":"悬浮圆球：关");tone(fabSwitch,fabOn?4:0);enable(fabSwitch,!wait);
        }
        if(teslaBtn!=null){tone(teslaBtn,teslaOn?3:1);enable(teslaBtn,!wait);}
    }
    void askCamera(){
        if(Hardware.camera(this)){
            camera=true;pendingCamera=false;info="相机权限已确认";
            Toast.makeText(this,info,Toast.LENGTH_SHORT).show();refresh();return;
        }
        requestTarget=target;
        if(denied&&!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)){
            pendingCamera=false;trace.permissionError("C1","相机未授权，请在应用设置中允许");
            dialogBuilder().setTitle("相机未授权").setMessage("请在本应用的系统权限页中开启相机。")
                .setPositiveButton("应用设置",(d,i)->appSettings()).setNegativeButton("返回",null).show();return;
        }
        try{requestPermissions(new String[]{Manifest.permission.CAMERA},51);}
        catch(RuntimeException ex){pendingCamera=false;trace.permissionError("C1",Hardware.explain(ex));}
    }
    @Override public void onRequestPermissionsResult(int id,String[] names,int[] result){
        super.onRequestPermissionsResult(id,names,result);
        if(id!=51)return;
        camera=Hardware.camera(this);denied=!camera;
        Trace t=new Trace(this,(requestTarget==FLOAT||requestTarget==DASH)?requestTarget:target);
        if(denied){pendingCamera=false;t.permissionError("C1","相机授权被拒绝");}
        else{info="相机已授权";if(t.get("failure").startsWith(CODE[t.target]+"-C1"))t.put("failure","");}
        resumeCamera();refresh();
    }
    private void resumeCamera(){
        if(pendingCamera&&live&&Hardware.camera(this)){
            pendingCamera=false;boolean forTest=pendingTest,forTesla=pendingTesla;pendingTest=false;pendingTesla=false;int chosen=requestTarget;
            ui.post(()->{if(live&&tab==HOME&&chosen==target&&!busy()){if(forTesla)openTeslaScreen();else if(forTest)toggleTestDisplay();else toggle();}});
        }
    }
    private Uri own(){return Uri.parse("package:"+getPackageName());}
    private Intent zeekr(){
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,own()).setPackage(Hardware.CONTROLLER);
    }
    private void settings(boolean floating){
        Intent[] options=floating?new Intent[]{zeekr(),new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,own()),
            new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)}:new Intent[]{zeekr(),
            new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,own()),new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)};
        String[] names=floating?new String[]{"极氪权限页","悬浮详情","悬浮列表"}:new String[]{"极氪权限页","应用详情","应用列表"};
        Trace t=floating?new Trace(this,FLOAT):trace;StringBuilder path=new StringBuilder();
        for(int i=0;i<options.length;i++){
            if(i>0)path.append("  /  ");path.append(names[i]);
            try{
                startActivity(options[i]);path.append(" 已打开");t.entry(path.toString());return;
            }catch(RuntimeException ex){path.append(" ").append(ex.getClass().getSimpleName());}
        }
        t.entry(path.toString());t.permissionError("A3","找不到授权入口 · "+path);
        Toast.makeText(this,"未打开授权页，已记录到"+SHORT[t.target]+"诊断",Toast.LENGTH_LONG).show();refresh();
    }
    private void overlaySettings(){settings(true);}
    private void appSettings(){settings(false);}
    private void toggle(){
        if(!live||tab!=HOME||waiting())return;
        DisplayService f=DisplayService.running;
        if(busy()){
            if(f!=null&&f.teslaOpen){f.closeTesla(false);info="已关闭全屏后视";}
            else if(f!=null){f.stopPlaybackOrService("已手动停止");info="已停止";}
            else{stopAll("已手动停止");info="已停止";}
            refresh();return;
        }
        reload();info="";
        if(changedBuild()&&(advanced||target!=FLOAT)){info="请先在高级面板选中控悬浮，再返回首页驻车复核";studio(1);return;}
        trace.begin(true,true,0);
        String issue=Hardware.carProblem(this);
        if(!issue.isEmpty()){
            trace.put("lamp",Hardware.carReport(this));
            trace.put("camera","未请求相机 · 车辆接口检查未通过");
            trace.error("L3",issue);refresh();return;
        }
        if(!camera){pendingCamera=true;askCamera();return;}
        if(target==FLOAT){
            trace.put("screen","主屏 #0   ·   TYPE_APPLICATION_OVERLAY 2038");
            trace.put("flow",overlay.report()+"    UID "+android.os.Process.myUid()+"\n"+
                "SYSTEM_ALERT_WINDOW    "+Hardware.permission(this,Hardware.SAW)+"\n"+
                "INTERNAL_SYSTEM_WINDOW（未申请）    "+Hardware.permission(this,Hardware.ISW));
            if(!overlay.allowed){
                trace.error("A1","悬浮检查未通过 · "+overlay.report());refresh();return;
            }
            if(f!=null&&f.fabOnly&&f.target==FLOAT)f.startAutoFromFab();
            else launch(0);
        }else if(target==DASH)pick(true);
        refresh();
    }
    private void pick(boolean start){pick(start,false);}
    private void pick(boolean start,boolean testOnly){
        if(target!=DASH||busy())return;
        try{
            ArrayList<Display> list=Hardware.candidates(this);
            if(list.isEmpty()){
                trace.put("screen",Hardware.screens(this));trace.error("D1","未发现 2560 × 536 仪表 · "+Hardware.screens(this));
                refresh();return;
            }
            int last=store.getInt("dashId",-1);
            if(start){
                for(Display d:list)if(d.getDisplayId()==last){launch(last,testOnly);return;}
                if(last<0&&list.size()==1){int id=list.get(0).getDisplayId();store.edit().putInt("dashId",id).apply();launch(id,testOnly);return;}
            }
            String[] entries=new String[list.size()];
            for(int j=0;j<list.size();j++)entries[j]=(list.get(j).getDisplayId()==last?"✓   ":"")+Hardware.detail(list.get(j));
            dialogBuilder().setTitle("手动选择 2560 × 536 仪表").setItems(entries,(dialog,index)->{
                Display d=list.get(index);if(target!=DASH||!live||tab!=HOME||busy())return;
                if(!Hardware.matches(d)){trace.error("D2","所选仪表已断开");return;}
                store.edit().putInt("dashId",d.getDisplayId()).apply();info="所选仪表   "+Hardware.detail(d);
                if(start)launch(d.getDisplayId(),testOnly);
            }).setNegativeButton("取消",null).show();
        }catch(RuntimeException ex){trace.error("D1",Hardware.explain(ex));}
    }
    private void launch(int display){launch(display,false);}
    private void launch(int display,boolean testOnly){
        if(!live||busy()||tab!=HOME)return;
        int selected=target;long token=++DisplayService.pendingToken;
        DisplayService.waiting=selected;
        Trace session=trace;
        try{
            Intent in=new Intent(this,DisplayService.class).putExtra("nonce",token)
                .putExtra("target",selected).putExtra("display",display).putExtra("side",testOnly?testSide:0)
                .putExtra("auto",!testOnly).putExtra("real",true).putExtra("test",testOnly);
            if(startForegroundService(in)==null)throw new IllegalStateException("未创建前台服务");
            new Handler(Looper.getMainLooper()).postDelayed(()->{
                if(DisplayService.waiting==selected&&DisplayService.pendingToken==token){
                    DisplayService.waiting=-1;session.error("S1","前台服务启动超时");
                }
            },6500);
        }catch(RuntimeException ex){DisplayService.waiting=-1;session.error("S1",Hardware.explain(ex));}
    }
    private void launchSpecial(boolean fabOnly,boolean openTesla){
        if(!live||waiting()||tab!=HOME)return;
        long token=++DisplayService.pendingToken;
        DisplayService.waiting=FLOAT;
        Trace session=trace;
        try{
            Intent in=new Intent(this,DisplayService.class).putExtra("nonce",token)
                .putExtra("target",FLOAT).putExtra("display",0).putExtra("side",0)
                .putExtra("auto",false).putExtra("real",true).putExtra("test",false)
                .putExtra("fabOnly",fabOnly).putExtra("openTesla",openTesla);
            if(startForegroundService(in)==null)throw new IllegalStateException("未创建前台服务");
            new Handler(Looper.getMainLooper()).postDelayed(()->{
                if(DisplayService.waiting==FLOAT&&DisplayService.pendingToken==token){
                    DisplayService.waiting=-1;session.error("S1","前台服务启动超时");
                }
            },6500);
        }catch(RuntimeException ex){DisplayService.waiting=-1;session.error("S1",Hardware.explain(ex));}
    }
    private void openReport(){
        if(waiting()||tab!=HOME)return;
        pendingCamera=false;
        Playback p=current();
        if(p!=null){p.capture();stopAll("已定格诊断，显示已停止");}
        tab=REPORT;reload();redraw();
    }
    private void back(){
        tab=HOME;reload();redraw();
    }
    private void row(int i,String key,String value,int fg){
        int y=272+i*66;
        block(46,y,1548,62,i%2==0?CARD:0xff151b26,12,0);
        label(72,y,232,62,key,24,MUTED,true);
        lines(304,y,1260,62,value,23,fg,2);
    }
    private void makeReport(){
        title(NAME[target]+"诊断","24款001补盲   /   v"+appVersion()+"   ·   "+Trace.now());
        label(620,29,454,64,"已定格   ·   请驻车拍下整屏",27,SEA,true);
        button(1094,23,286,74,"详细记录",26,this::moreReport);
        tone(button(1396,23,198,74,"返回",27,this::back),2);
        boolean f=target==FLOAT,d=target==DASH;
        String fail=trace.get("failure"),last=trace.get("last");
        String compat=Hardware.carProblem(this);
        if(fail.isEmpty()&&!compat.isEmpty())fail="当前环境 · "+compat;
        String when=trace.or("when","—");
        String summary=trace.or("latest","还没有开始测试");
        boolean broken=!fail.isEmpty(),unavailable=f&&!overlay.allowed;
        int edge=broken?0xff80413d:0xff335750;
        block(46,117,1548,141,broken?0xff382427:0xff152a2b,22,edge);
        label(74,124,1350,48,broken?(trace.get("failure").isEmpty()?"当前兼容性检查":"本次异常     "+when):"最近状态     "+summary,26,broken?RED:SEA,true);
        String issue=broken?fail:!last.isEmpty()?"上次异常   "+when+"    "+last:
            unavailable?"当前悬浮检查未通过。请核对下方系统悬浮、AppOps 和实际显示结果。":
            trace.get("start").isEmpty()?"返回后可开启「测试画面」或「打灯联动」查看效果。":"未记录到异常。请同时核对实际屏幕是否有画面。";
        lines(74,171,1486,77,issue,26,WHITE,2);
        row(0,"测试方式",trace.or("start","尚未开始")+"     "+trace.or("mode","打灯联动    8 号实拍")+
            "     /     "+summary,WHITE);
        if(f){
            row(1,"悬浮授权",overlay.report()+"     ·     "+trace.or("entry","尚未打开授权页"),overlay.allowed?SEA:HOT);
            row(2,"授权检查","SYSTEM_ALERT_WINDOW    "+Hardware.permission(this,Hardware.SAW)+"\nINTERNAL_SYSTEM_WINDOW（未申请）    "+Hardware.permission(this,Hardware.ISW),WHITE);
        }else{
            int id=store.getInt("dashId",-1);
            row(1,"可见屏幕",Hardware.screens(this),WHITE);
            row(2,"目标仪表",(id>0?"上次选择 #"+id:"尚未选择")+"     /     "+trace.or("screen","等待 2560 × 536 副屏"),WHITE);
        }
        String hudInfo=Hardware.hudEnabled(this)?("HUD "+(Hardware.hudDisplay(this)>0?"#"+Hardware.hudDisplay(this):"未选屏")+" · "+trace.or("hud","待显示")):"HUD 已关";
        row(3,"窗口与位置",trace.or("window","尚未建窗")+"   ·   "+hudInfo+"\n"+(d?Hardware.dims(dash):saved.summary()+"   TextureView"),WHITE);
        row(4,"相机授权",(camera?"已授权    /    ":"")+Hardware.cameras(this),camera?WHITE:HOT);
        row(5,"画面与首帧",trace.or("camera","尚未启动"),WHITE);
        row(6,"打灯与采样",(!compat.isEmpty()?Hardware.carReport(this):trace.or("lamp","尚未监听"))+"\n"+trace.or("history","light_zeekr   ·   0x401B / 0x401C   ·   区 0"),WHITE);
        row(7,"车机环境","Android "+Build.VERSION.RELEASE+"     /     API "+Build.VERSION.SDK_INT+"     /     "+Build.MODEL+
          "     /     UID "+android.os.Process.myUid()+"     /     "+getPackageName(),MUTED);
        label(52,813,1240,62,"本页保留最近报错。返回后手动开启测试，切换位置不会自动显示。",25,HOT,true);
        watermark(815);
    }
    private void moreReport(){
        String s=Hardware.carReport(this)+"\n\n"+trace.more()+"\n\n本次权限检查    "+trace.get("flow")+"\n当前悬浮    "+overlay.report()+
          "\nSYSTEM_ALERT_WINDOW    "+Hardware.permission(this,Hardware.SAW)+
          "\nINTERNAL_SYSTEM_WINDOW（未申请）    "+Hardware.permission(this,Hardware.ISW)+
          "\n相机    "+Hardware.cameras(this)+"\n\n屏幕    "+Hardware.screens(this);
        if(target==DASH)s+="\n取景    "+java.util.Arrays.toString(dash);
        dialogBuilder().setTitle(NAME[target]+"  /  24款001补盲  ·  详细记录").setMessage(s).setPositiveButton("关闭",null).show();
    }
}
