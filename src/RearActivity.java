package com.zeekrview.parked;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.os.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import static com.zeekrview.parked.Policy.*;

/** In-app 3-camera rearview Activity so car Home/app dock buttons always exit cleanly, while Close returns to Desktop. */
public final class RearActivity extends Activity {
    static RearActivity active;
    final Handler ui=new Handler(Looper.getMainLooper());
    FrameLayout root,stage;
    Video video;
    TextView closeBtn,rearTag,leftTag,rightTag,ratioTag,zoomTag;
    int ratio,focus,zoom;
    private void applyLayout(){
        if(video==null)return;
        video.layoutRear(ratio,focus);
        video.rearZoom(zoom);
        zoomTag.setText("后视 "+(100+10*zoom)+"%");
        ratioTag.setText("后视 "+rearRatio(ratio)+"% · 比例");
        leftTag.setText(focus==1?"恢复双侧":"◀ 左后放大");
        rightTag.setText(focus==2?"恢复双侧":"右后放大 ▶");
        leftTag.setVisibility(focus==2?View.GONE:View.VISIBLE);
        rightTag.setVisibility(focus==1?View.GONE:View.VISIBLE);
    }
    private void abort(String reason){
        if(closing)return;
        Toast.makeText(this,reason,Toast.LENGTH_SHORT).show();
        DisplayService.emergency(this);
        if(!closing)exit(false);
    }
    int stageW,stageH;
    int[] stageInsets={0,0,0,0};
    boolean closing;
    Lamp guard;
    private long waitingGear;
    private final Runnable awaitPark=new Runnable(){
        public void run(){
            if(closing)return;
            if(guard.safe(true)){startParked();return;}
            if(SystemClock.elapsedRealtime()-waitingGear>=2000){abort("全屏后视要求 P 挡 · "+guard.status());return;}
            ui.postDelayed(this,80);
        }
    };
    final Runnable watch=new Runnable(){public void run(){
        if(closing||video==null)return;
        if(!guard.safe(true)){abort("驻车状态已变化，后视已关闭");return;}
        String error=video.error(android.os.SystemClock.elapsedRealtime());
        if(!error.isEmpty()){abort(error);return;}
        ui.postDelayed(this,100);
    }};

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        active=this;
        getWindow().setStatusBarColor(Panel.BG);
        getWindow().setNavigationBarColor(Panel.BG);
        root=new FrameLayout(this);
        root.setBackgroundColor(Panel.BG);
        setContentView(root);
        if(!Hardware.camera(this)){
            Toast.makeText(this,"请先授予相机权限",Toast.LENGTH_SHORT).show();
            exit(false);return;
        }
        guard=new Lamp(this,true);
        waitingGear=SystemClock.elapsedRealtime();awaitPark.run();
    }
    private void startParked(){
        stage=new FrameLayout(this);
        stage.setBackgroundColor(0xff080c14);
        root.addView(stage,new FrameLayout.LayoutParams(-1,-1));

        try{
            CameraManager cm=getSystemService(CameraManager.class);
            if(cm==null)throw new IllegalStateException("CameraManager 不可用");
            video=new Video(this,cm,0,new int[]{0,0,0,0,Hardware.zoom(this),-15,-20,15,-20},reason->ui.post(()->{
                abort(reason);
            }));
            video.setTeslaMode(true);
            video.configureViews(Hardware.centerEffective(this,false),Hardware.centerEffective(this,true),
                Hardware.hudEffective(this,false),Hardware.hudEffective(this,true),Hardware.hudBox(this)[5]);
            video.onRearSource=lbl->{if(rearTag!=null)rearTag.setText(lbl+" · 切换");};
            stage.addView(video,0,new FrameLayout.LayoutParams(-1,-1));
            ui.postDelayed(watch,100);
        }catch(RuntimeException|LinkageError ex){
            abort("后视启动失败 · "+Hardware.explain(ex));return;
        }

        closeBtn=makePill("✕   关闭",Gravity.TOP|Gravity.LEFT,0xffff958a,0xf2a6262c);
        closeBtn.setOnClickListener(v->exit(true));
        rearTag=makePill("流媒体后视 · 切换",Gravity.TOP|Gravity.RIGHT,0xcc6ce3c9,0xe6142330);
        rearTag.setOnClickListener(v->{
            if(video!=null){
                boolean use8=video.toggleRearChannel();
                rearTag.setText(use8?"后视全景 · 8 号 · 切换":"请求 3 号 · 等待画面");
            }
        });
        leftTag=makePill("◀ "+SIDE[1],Gravity.BOTTOM|Gravity.LEFT,0xcc4ade80,0xd9121a23);
        rightTag=makePill(SIDE[2]+" ▶",Gravity.BOTTOM|Gravity.RIGHT,0xcc4ade80,0xd9121a23);

        zoom=clamp(Hardware.prefs(this).getInt("rear_zoom",0),0,2);
        zoomTag=makePill("",Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,0xff6ce3c9,0xe6142330);
        zoomTag.setOnClickListener(v->{
            zoom=(zoom+1)%3;
            Hardware.prefs(this).edit().putInt("rear_zoom",zoom).apply();
            applyLayout();
        });
        ratio=clamp(Hardware.prefs(this).getInt("rear_ratio",1),0,2);
        ratioTag=makePill("",Gravity.TOP|Gravity.CENTER_HORIZONTAL,0xff6ce3c9,0xe6142330);
        ratioTag.setOnClickListener(v->{
            ratio=(ratio+1)%3;
            Hardware.prefs(this).edit().putInt("rear_ratio",ratio).apply();
            applyLayout();
        });
        leftTag.setOnClickListener(v->{focus=focus==1?0:1;applyLayout();});
        rightTag.setOnClickListener(v->{focus=focus==2?0:2;applyLayout();});
        applyLayout();
        root.setOnApplyWindowInsetsListener((v,insets)->{
            v.post(()->layoutStage(v.getWidth(),v.getHeight()));
            return v.onApplyWindowInsets(insets);
        });
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int w=r-l,h=b-t;
            if(!closing&&w>0&&h>0&&(w!=or-ol||h!=ob-ot||l!=ol||t!=ot))root.post(()->layoutStage(w,h));
        });
    }

    void layoutStage(int w,int h){
        if(closing||stage==null||w<=0||h<=0)return;
        stageInsets=Policy.rearStageInsets(w,h);
        Rect visible=Hardware.visibleContent(root,w,h);
        stageInsets[0]=Math.max(stageInsets[0],visible.left);
        stageInsets[1]=Math.max(stageInsets[1],visible.top);
        stageInsets[2]=Math.max(stageInsets[2],w-visible.right);
        stageInsets[3]=Math.max(stageInsets[3],h-visible.bottom);
        stageW=Math.max(1,w-stageInsets[0]-stageInsets[2]);
        stageH=Math.max(1,h-stageInsets[1]-stageInsets[3]);
        FrameLayout.LayoutParams slp=(FrameLayout.LayoutParams)stage.getLayoutParams();
        slp.width=stageW;slp.height=stageH;slp.gravity=Gravity.LEFT|Gravity.TOP;
        slp.setMargins(stageInsets[0],stageInsets[1],stageInsets[2],stageInsets[3]);
        stage.setLayoutParams(slp);

        int btnH=clamp(Math.round(stageH*.105f),96,132);
        int tagH=clamp(Math.round(stageH*.075f),68,96);
        int edgeM=clamp(Math.round(stageH*.025f),22,36);
        int ratioH=Math.min(tagH,Math.max(44,stageW/21));
        sizePill(ratioTag,ratioH,ratioH*3,edgeM,0xff6ce3c9,0xe6142330);
        sizePill(zoomTag,ratioH,ratioH*3,edgeM,0xff6ce3c9,0xe6142330);
        zoomTag.setVisibility(stageW<10*tagH?View.GONE:View.VISIBLE);
        if(stageW<btnH*13){
            FrameLayout.LayoutParams rp=(FrameLayout.LayoutParams)ratioTag.getLayoutParams();
            rp.setMargins(0,btnH+edgeM+8,0,0);ratioTag.setLayoutParams(rp);
        }
        sizePill(closeBtn,btnH,Math.round(btnH*2.85f),edgeM,0xffff958a,0xf2a6262c);
        sizePill(rearTag,btnH,Math.round(btnH*4.25f),edgeM,0xcc6ce3c9,0xe6142330);
        sizePill(leftTag,tagH,Math.round(tagH*2.8f),edgeM,0xcc4ade80,0xd9121a23);
        sizePill(rightTag,tagH,Math.round(tagH*2.8f),edgeM,0xcc4ade80,0xd9121a23);
    }

    private TextView makePill(String text,int gravity,int borderCol,int bgCol){
        TextView t=new TextView(this);
        t.setText(text);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);t.setIncludeFontPadding(false);t.setSingleLine(true);
        stage.addView(t,new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,96,gravity));
        sizePill(t,96,260,24,borderCol,bgCol);
        return t;
    }

    private void sizePill(TextView t,int h,int minW,int margin,int borderCol,int bgCol){
        if(t==null)return;
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,h*.36f);
        t.setMinWidth(minW);
        int padX=Math.max(28,Math.round(h*.32f));
        t.setPadding(padX,0,padX,0);
        GradientDrawable g=new GradientDrawable();
        g.setColor(bgCol);g.setCornerRadius(h*.32f);g.setStroke(Math.max(3,h/24),borderCol);
        t.setBackground(g);
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)t.getLayoutParams();
        lp.width=FrameLayout.LayoutParams.WRAP_CONTENT;lp.height=h;
        lp.setMargins(margin,margin,margin,margin);
        t.setLayoutParams(lp);
    }

    void exit(boolean goHome){
        if(closing)return;
        closing=true;
        ui.removeCallbacks(watch);ui.removeCallbacks(awaitPark);if(guard!=null)guard.close();
        if(video!=null){video.stop();video=null;}
        if(active==this)active=null;
        DisplayService svc=DisplayService.running;
        if(svc!=null&&svc.teslaOpen){
            svc.closeTesla(goHome);
        }else if(goHome){
            try{
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }catch(RuntimeException ignored){}
        }
        // Use finish() (not finishAndRemoveTask) so closing rearview never triggers OEM/Android task-kill of DisplayService.
        finish();
        overridePendingTransition(0,0);
    }

    @Override public void onBackPressed(){if(focus!=0){focus=0;applyLayout();}else exit(true);}
    @Override protected void onPause(){
        super.onPause();
        PowerManager power=getSystemService(PowerManager.class);
        if(!closing&&power!=null&&!power.isInteractive())DisplayService.emergency(this);
        if(!closing)exit(false);
    }
    @Override protected void onDestroy(){
        ui.removeCallbacksAndMessages(null);if(guard!=null)guard.close();
        if(video!=null){video.stop();video=null;}
        if(active==this)active=null;
        super.onDestroy();
    }
}
