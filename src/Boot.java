package com.zeekrview.parked;
import android.app.*;
import android.content.*;
public final class Boot extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())||!Hardware.prefs(c).getBoolean("boot_hint",false))return;
        NotificationManager n=c.getSystemService(NotificationManager.class);
        if(n==null||!n.areNotificationsEnabled())return;
        n.createNotificationChannel(new NotificationChannel("startup","开机提醒",NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open=PendingIntent.getActivity(c,7,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE);
        n.notify(701,new Notification.Builder(c,"startup").setSmallIcon(c.getResources().getIdentifier("notification","drawable",c.getPackageName()))
            .setContentTitle("001补盲").setContentText("驻车后点击打开，检查影像与权限").setAutoCancel(true).setContentIntent(open).build());
    }
}
