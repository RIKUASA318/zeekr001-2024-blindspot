package com.zeekrview.parked;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static com.zeekrview.parked.Policy.*;

public final class Studio extends Panel {
    private SharedPreferences prefs;
    private int tab;
    private String note="";
    private int[] cfg;
    private int[] right,other;
    private boolean split;
    private void loadDraft(){
        split=Hardware.split(this);
        right=Hardware.hudBox(this);
        other=Hardware.hudFor(this,1);
        if(Hardware.mirrorFor(this,1))other[2]=100-other[2];
    }
    private boolean dirty(){
        return split!=Hardware.split(this)||!Arrays.equals(right,Hardware.hudBox(this))
            ||(split&&!Arrays.equals(other,Hardware.hudFor(this,1)));
    }
    private void leave(int next){
        Runnable go=()->{if(next<0)finish();else{loadDraft();tab=next;note="";redraw();}};
        if(tab==3&&dirty())dialogBuilder().setMessage("放弃未保存的投影调整？")
            .setNegativeButton("继续调整",null).setPositiveButton("放弃",(d,i)->go.run()).show();
        else go.run();
    }
    @Override public void onBackPressed(){leave(-1);}
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        b.putInt("tab",tab);b.putBoolean("left",left);b.putBoolean("split",split);
        b.putIntArray("right",right);b.putIntArray("other",other);
    }
    private String status(Point size,int[] rect){
        return "X "+rect[0]+"   Y "+rect[1]+"    "+rect[2]+" × "+rect[3]+" px    "+cfg[6]+"%    "+
            (rect[0]<size.x*.4f?"注意：与左侧参考区重叠":"未进入左侧参考区");
    }
    private boolean left;
    private TextView footer;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs=Hardware.prefs(this);
        tab=clamp(getIntent().getIntExtra("tab",0),0,3);
        loadDraft();left=getIntent().getBooleanExtra("left",false);
        if(b!=null&&b.containsKey("right")){tab=b.getInt("tab");left=b.getBoolean("left");split=b.getBoolean("split");right=b.getIntArray("right");other=b.getIntArray("other");}
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);
        if(prefs!=null&&prefs.getInt("theme_mode",0)==0)redraw();
    }
    @Override protected void onResume(){super.onResume();if(scale>0)redraw();}
    void message(String s){note=s;if(footer!=null)text(footer,s);}
    void redraw(){
        if(scale<=0||isFinishing())return;
        page.removeAllViews();
        light=!night(this);
        page.setBackgroundColor(color(BG));
        button(64,36,210,82,"‹ 返回",29,()->leave(-1));
        String[] names={"悬浮窗","设备检测","备份与更新","投影校准"};
        for(int i=0;i<4;i++){
            int index=i;
            tone(button(320+i*315,36,295,82,names[i],27,()->{if(index!=tab)leave(index);}),i==tab?4:0);
        }
        block(64,150,1512,602,CARD,32,LINE);
        switch(tab){case 0:appearance();break;case 1:checks();break;case 2:files();break;default:calibrate();}
        footer=lines(74,765,1490,114,note,25,MUTED,3);
    }
    void row(int row,String title,String key,String... values){
        int y=174+row*94;
        label(110,y,300,74,title,27,WHITE,true);
        int step=1100/values.length;
        for(int i=0;i<values.length;i++){
            int n=i;
            tone(button(426+i*step,y,step-14,73,values[i],25,()->{
                if(!idle())return;
                SharedPreferences.Editor e=prefs.edit().putInt(key,n);
                if(key.equals("style")){
                    Box box=Hardware.box(this);
                    boolean locked=box.locked;box.locked=false;
                    box.size(Math.round(box.sw*(n==2?.42f:n==1?.23f:.30f)));
                    box.locked=locked;
                    Hardware.save(this,box);
                }
                e.apply();note="已保存，下一次启动时应用";redraw();
            }),prefs.getInt(key,key.equals("opacity")?2:0)==i?4:0);
        }
    }
    boolean idle(){
        if(DisplayService.running==null&&DisplayService.waiting<0)return true;
        message("请先停止显示并关闭悬浮圆球，再修改配置");return false;
    }
    void appearance(){
        row(0,"窗口预设","style","标准","极简","大屏");
        row(1,"关灯后收起","delay","0.8 秒","1 秒","1.5 秒","2 秒");
        row(2,"窗口圆角","curve","标准","直角","大圆角");
        row(3,"边框颜色","edge","蓝色","薄荷绿","琥珀色","白色");
        row(4,"边框不透明度","opacity","关闭","31%","63%","100%");
        boolean split=prefs.getBoolean("split_pos",false);
        button(110,650,690,76,"左右独立位置   "+(split?"已开启":"已关闭"),26,()->{
            if(idle()){prefs.edit().putBoolean("split_pos",!split).apply();redraw();}
        });
        button(824,650,690,76,"恢复窗口推荐值",26,()->{
            if(!idle())return;
            SharedPreferences.Editor e=prefs.edit();
            for(String k:"style delay curve edge opacity split_pos left1 left2 top1 top2".split(" "))e.remove(k);
            e.apply();
            Box box=Hardware.box(this);box.reset();box.locked=true;Hardware.save(this,box);
            note="已恢复窗口推荐值";redraw();
        });
        if(note.isEmpty())note="极简模式隐藏边框。开启独立位置后，在高级面板解锁，分别拖动左右测试窗再固定。普通联动时双闪或灯态丢失会收起，手动测试除外。";
    }
    private final Runnable poll=new Runnable(){
        public void run(){
            if(tab!=1||isFinishing()||isDestroyed())return;
            for(int i=0;i<3;i++)if(values[i]!=null)text(values[i],reading(i));
            ui.postDelayed(this,500);
        }
    };
    private final TextView[] values=new TextView[3];
    @Override protected void onPause(){ui.removeCallbacks(poll);super.onPause();}
    private String reading(int i){
        DisplayService f=DisplayService.running;
        Playback p=f==null?null:f.engine;
        Lamp l=p==null?null:p.lamp;
        if(i==0)return l==null?"未监听，请先在首页启动联动":p.signal()+"   "+l.logic.counts();
        if(i==1)return l==null?"联动时检测，未确认前请手动关闭":l.gearState;
        if(p==null)return "未取流，请驻车分别核实左后、右后和后视方向";
        return p.hasImage()?p.state:"当前无实时画面 · "+p.signal();
    }
    void checks(){
        Display d=Hardware.findDisplay(this,Hardware.hudDisplay(this));
        String fingerprint=Build.FINGERPRINT;
        String last=prefs.getString("checked_build","");
        String[] names={"Android 构建","相机与悬浮窗","可见摄像头","灯光信号","倒车避让","当前影像","HUD 副屏"};
        String[] data={Build.MODEL+"   /   "+Build.DISPLAY,
          (Hardware.camera(this)?"相机已授权":"相机待授权")+"   /   "+(new Hardware.Overlay(this).allowed?"悬浮已授权":"悬浮待授权"),
          Hardware.cameras(this),reading(0),reading(1),reading(2),
          d==null?"所选副屏不可用":Hardware.hudBoxInfo(this,d)};
        for(int i=0;i<data.length;i++){
            label(115,175+i*65,290,62,names[i],26,WHITE,true);
            TextView value=label(405,175+i*65,1110,62,data[i],24,MUTED,false);
            if(i>=3&&i<=5)values[i-3]=value;
        }
        ui.removeCallbacks(poll);ui.postDelayed(poll,500);
        button(115,649,275,72,"刷新读数",26,this::redraw);
        tone(button(405,649,290,72,"紧急停止",26,()->{
            DisplayService.emergency(this);redraw();message("已停止，打开应用时联动已关闭");
        }),3);
        button(710,649,795,72,"驻车核对并记录系统版本",26,()->{
            if(!idle())return;
            if(!Hardware.camera(this)||!new Hardware.Overlay(this).allowed){
                message("请先在设置中授权相机和中控悬浮窗，再进行驻车测试");return;
            }
            dialogBuilder().setTitle("记录当前系统构建？")
                .setMessage("请先驻车核对左右方向、双闪收起、倒车避让及原车影像。此记录仅代表手动确认，无法证明兼容。")
                .setNegativeButton("取消",null).setPositiveButton("已核对",(dialog,which)->{
                    if(!idle())return;
                    prefs.edit().putString("checked_build",fingerprint).apply();redraw();
            }).show();
        });
        note=(Hardware.needsReview(this)?"系统变化，请在首页驻车复核 60 秒":last.isEmpty()?"尚未核对":last.equals(fingerprint)?"当前构建已由用户记录":"检测到系统变化，请重新验证")+
            "。预设为 8295 / OS 7.2.5，环视 #8，后视 #3。能枚举摄像头不代表能取流。仅自动联动尝试读取挡位。";
    }
    void files(){
        label(110,184,900,70,"本地配置   /   001补盲  1.5.0 候选版",32,WHITE,true);
        if(ConfigStore.available(prefs))button(1020,180,479,80,"恢复导入前配置",25,()->{
            if(!idle())return;
            dialogBuilder().setTitle("恢复上次导入前的配置？")
                .setMessage("将覆盖导入后的显示调整并关闭打开应用时联动。")
                .setNegativeButton("取消",null).setPositiveButton("恢复",(d,i)->{
                    if(idle())applyDisplay(null);
                }).show();
        });
        button(110,283,675,90,"导出配置",28,()->document(true));
        button(824,283,675,90,"导入配置",28,()->{if(idle())document(false);});
        boolean hint=prefs.getBoolean("boot_hint",false);
        button(110,401,675,90,"开机提醒   "+(hint?"已开启":"已关闭"),27,()->{
            if(!hint&&Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},81);
            prefs.edit().putBoolean("boot_hint",!hint).apply();redraw();
        });
        button(824,401,675,90,"清除本机诊断记录",26,()->{
            if(!idle())return;
            dialogBuilder().setTitle("清除本机诊断记录？")
                .setMessage("仅删除应用保存的诊断和异常记录，不改变画面设置和权限。")
                .setNegativeButton("取消",null).setPositiveButton("清除",(dialog,which)->{
                    if(!idle())return;
                    getSharedPreferences("001.reports",MODE_PRIVATE).edit().clear().apply();
                    message("本机诊断记录已清除");
                }).show();
        });
        boolean link=prefs.getBoolean("launch_link",false);
        button(110,519,675,90,"打开应用时联动   "+(link?"已开启":"已关闭"),27,()->{
            if(!link&&!Build.FINGERPRINT.equals(prefs.getString("checked_build",""))){
                message("请先在设备检测中核对并记录当前构建");return;
            }
            prefs.edit().putBoolean("launch_link",!link).apply();redraw();
        });
        button(824,519,675,90,"核对本地 APK 版本和签名",26,()->{
            try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).putExtra(Intent.EXTRA_LOCAL_ONLY,true).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),12);}
            catch(Exception e){message("未找到文件选择器");}
        });
        lines(110,624,1370,112,"开机仅提醒，打开应用后可自动监听。仅对已核对的系统和中控悬浮生效。\n导入会替换显示设置，不含授权、日志和启动项。仅选择本地文件。",24,MUTED,2);
    }
    private void applyDisplay(Map<String,Object> values){
        ConfigStore.replace(prefs,values);
        loadDraft();
        note=(values==null?"已恢复":"已导入，可恢复上一次配置")+"。打开应用时联动已关闭，请驻车核对。";
        redraw();
    }
    private String compare(Uri uri)throws Exception{
        File file=File.createTempFile("candidate",".apk",getCacheDir());
        try{
            try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(file)){
                byte[] buf=new byte[16384];int total=0;
                for(int n;(n=in.read(buf))!=-1;){
                    if(n==0||(total+=n)>64*1024*1024)throw new IOException();
                    out.write(buf,0,n);
                }
            }
            PackageManager pm=getPackageManager();
            PackageInfo installed=pm.getPackageInfo(getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo apk=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
            if(apk==null||!getPackageName().equals(apk.packageName))return "无效文件或应用包名不同";
            if(apk.signingInfo==null||!Arrays.equals(installed.signingInfo.getApkContentsSigners(),apk.signingInfo.getApkContentsSigners()))
                return "签名不同，请勿覆盖安装";
            long candidate=apk.getLongVersionCode(),local=installed.getLongVersionCode();
            return "包名和签名匹配 · 当前版本码 "+local+" / 文件版本码 "+candidate+
                (candidate>local?" · 版本较新":candidate==local?" · 同版本":" · 旧版本");
        }finally{file.delete();}
    }
    void document(boolean save){
        Intent intent=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .putExtra(Intent.EXTRA_LOCAL_ONLY,true).addCategory(Intent.CATEGORY_OPENABLE).setType(save?"text/plain":"*/*");
        if(save)intent.putExtra(Intent.EXTRA_TITLE,"001-display.txt");
        try{startActivityForResult(intent,save?10:11);}
        catch(Exception e){message("车机未提供文件选择器");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())){message("请选择系统文档");return;}
        new Thread(()->{
            try{
                if(request==12){
                    String summary=compare(uri);ui.post(()->message(summary));
                }else if(request==10){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        SettingsFile.write(prefs.getAll(),out);
                    }
                    ui.post(()->message("配置已导出"));
                }else{
                    Map<String,Object> values;
                    try(InputStream in=getContentResolver().openInputStream(uri)){values=SettingsFile.read(in);}
                    ui.post(()->{
                        if(!isFinishing()&&!isDestroyed())dialogBuilder().setTitle("替换显示配置？")
                            .setMessage("将加载 "+values.size()+" 项设置。保留一次恢复机会，并关闭打开应用时联动。")
                            .setNegativeButton("取消",null).setPositiveButton("应用",(dialog,which)->{
                                if(!idle())return;
                                applyDisplay(values);
                            }).show();
                    });
                }
            }catch(Exception e){ui.post(()->message("操作失败，请检查文件格式和权限"));}
        }).start();
    }
    private void calibrate(){
        Display d=Hardware.findDisplay(this,Hardware.hudDisplay(this));
        Point size=new Point();if(d!=null)d.getRealSize(size);
        boolean real=size.x>0&&size.y>0;
        if(!real){size.x=1024;size.y=576;}
        cfg=left&&split?other:right;
        boolean mirror=left&&!split&&Hardware.hudLeftMirror(this);
        float fit=Math.min(925f/size.x,470f/size.y);
        int w=Math.round(size.x*fit),h=Math.round(size.y*fit);
        int x=580-w/2,y=465-h/2;
        label(110,165,950,60,(real?"副屏 ":"示例 ")+size.x+" × "+size.y+"     "+(left?"左后":"右后")+(mirror?" · 左右镜像":"")+"    拖动定位 · 双指缩放",25,WHITE,true);
        block(x,y,w,h,light?0xff142942:0xff101e30,12,0);
        block(x,y,Math.round(w*.4f),h,light?0xff77532b:0xff583d23,10,0);
        int[] r=hudRect(size.x,size.y,cfg,mirror);
        View frame=new View(this);
        frame.setBackground(shape(light?0xff307be0:0xff235796,9,light?0xff8bcaff:0xff77ace4));
        place(frame,x+Math.round(r[0]*fit),y+Math.round(r[1]*fit),Math.round(r[2]*fit),Math.round(r[3]*fit));
        View touch=new View(this);place(touch,x,y,w,h);
        touch.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY,span;
            int bx,by,zoom;
            public boolean onTouch(View v,MotionEvent e){
                int a=e.getActionMasked();
                if(a==MotionEvent.ACTION_DOWN){startX=e.getX();startY=e.getY();bx=cfg[2];by=cfg[3];span=0;}
                if(e.getPointerCount()==2){
                    float distance=(float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));
                    if(span==0){span=Math.max(1,distance);zoom=cfg[6];}
                    setHud(cfg,6,Math.round(zoom*distance/span));
                }else if(a==MotionEvent.ACTION_MOVE&&span==0){
                    setHud(cfg,2,bx+Math.round((mirror?-1:1)*100*(e.getX()-startX)/Math.max(1,px((size.x-r[2])*fit))));
                    setHud(cfg,3,by+Math.round(100*(e.getY()-startY)/Math.max(1,px((size.y-r[3])*fit))));
                }
                int[] rect=hudRect(size.x,size.y,cfg,mirror);
                FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)frame.getLayoutParams();
                lp.width=px(rect[2]*fit);lp.height=px(rect[3]*fit);
                lp.leftMargin=dx+px(x+rect[0]*fit);lp.topMargin=dy+px(y+rect[1]*fit);frame.setLayoutParams(lp);
                message(status(size,rect)+"\n琥珀色为车速、导航避让示意，非实测。请驻车核对。");
                if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL)redraw();
                return true;
            }
        });
        tone(button(1080,175,210,70,"左后",26,()->{left=true;redraw();}),left?4:0);
        tone(button(1310,175,210,70,"右后",26,()->{left=false;redraw();}),left?0:4);
        button(1080,255,440,70,split?"左右独立 · 点按合并":"左右联动 · 点按分开",25,()->{
            if(split)dialogBuilder().setMessage("以右侧参数重新联动？左侧独立位置将被替换。")
                .setNegativeButton("取消",null).setPositiveButton("联动",(dialog,i)->{split=false;redraw();}).show();
            else{other=right.clone();if(Hardware.hudLeftMirror(this))other[2]=100-other[2];split=true;redraw();}
        });
        String[] corners={"左上","右上","左下","右下"};
        for(int i=0;i<4;i++){
            int k=i;
            button(1080+i%2*230,335+i/2*80,210,70,corners[i],25,()->{
                cfg[2]=((k%2==0)^mirror)?5:95;cfg[3]=k<2?5:95;redraw();
            });
        }
        button(1080,495,210,70,"− 5%",26,()->{setHud(cfg,6,cfg[6]-5);redraw();});
        button(1310,495,210,70,"＋ 5%",26,()->{setHud(cfg,6,cfg[6]+5);redraw();});
        button(1080,575,210,70,"推荐位置",25,()->{for(int i:Hardware.POSITION)cfg[i]=HUD_DEFAULT[i];redraw();});
        button(1310,575,210,70,"撤销全部",25,()->{loadDraft();redraw();});
        tone(button(1080,655,440,70,"保存两侧位置",26,()->{
            Hardware.savePair(this,right,other,split);
            DisplayService f=DisplayService.running;if(f!=null)f.syncHud();
            message(status(size,hudRect(size.x,size.y,cfg,mirror))+"\n已保存。参考区非实测，请驻车核对两侧是否遮挡原厂信息。");
        }),4);
        note=status(size,r)+"\n琥珀色为车速、导航避让示意，非实测。请驻车核对。";
    }
}
