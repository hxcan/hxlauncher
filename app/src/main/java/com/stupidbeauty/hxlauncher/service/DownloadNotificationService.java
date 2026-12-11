package com.stupidbeauty.hxlauncher.service;

import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.LocaleList;
import android.os.Vibrator;
import com.stupidbeauty.hxlauncher.LauncherActivity;
import com.stupidbeauty.hxlauncher.R;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.GregorianCalendar;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.app.NotificationChannel;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import com.google.protobuf.InvalidProtocolBufferException;
import com.koushikdutta.async.http.server.AsyncHttpServer;
import com.koushikdutta.async.http.server.AsyncHttpServerRequest;
import com.koushikdutta.async.http.server.AsyncHttpServerResponse;
import com.koushikdutta.async.http.server.HttpServerRequestCallback;
import com.stupidbeauty.exist.ExistMessageContainer;
import com.stupidbeauty.exist.ServicePublisher;
import com.stupidbeauty.lanime.Constants;
import com.stupidbeauty.shutdownat2100.Sda2FunctionName;
import com.stupidbeauty.shutdownat2100.Sda2Message;
import static com.stupidbeauty.shutdownat2100.Sda2FunctionName.CheckTime;

public class DownloadNotificationService extends Service
{
  private Notification continiusNotification=null; //!<记录的通知

  private int NOTIFICATION = 163731;

  private NotificationManager mNM;

  private long lastPublishTimestamp=0; //!<记录的上次发布局域网服务的时间戳。
  private String callbackIp="127.0.0.1"; //!<回调的IP。

  private static final String TAG = "DownloadNotificationService"; //!< 输出调试信息时使用的标记。
  private static final String LanServiceName = "com.stupidbeauty.shutdownat2100.android"; //!<局域网服务名字。
  private static final int LanServicePort = 9521; //!<局域网服务的端口号。
  private static final ExistMessageContainer.ServicePublishMessage.ServiceProtocolType LanServiceProtocolType = ExistMessageContainer.ServicePublishMessage.ServiceProtocolType.UDP; //!<服务协议类型是UDP。

  @Override
  public IBinder onBind(Intent intent) 
  {
    return null;
  }
	
  @Override
  /**
  * 服务被启动。也可能是重新启动。
  *\/
  public int onStartCommand(Intent intent, int flags, int startId) 
  {
    Log.d(TAG,"onStartCommand,180"); //Debug.

    String contentText = getString(R.string.app_name);

    if (intent!=null)
    {
      Bundle extras=intent.getExtras(); //获取参数包。
      String packageName=extras.getString("applicationName"); //get the progress value.

      contentText = packageName;
    }

    showNotification(contentText);

    try
    {
      startForeground(NOTIFICATION, continiusNotification); //显示在前台
    }
    catch (android.app.ForegroundServiceStartNotAllowedException e)
    {
      // Android 12+ (API 31 起) 限制后台启动前台服务。若本服务是用普通 startService()
      // 启动的，系统会以 mAllowStartForeground=false 拒绝 startForeground()，
      // 抛出的异常若不捕获会在 main 线程逃逸，导致整个进程崩溃。
      // 这里降级处理：showNotification() 已经通过 NotificationManager.notify() 发出普通通知，
      // 下载进度提示依然可见，只是不再作为前台服务运行。
      Log.w(TAG,"startForeground 被系统拒绝，降级为普通通知。" + e.getMessage());
    }
    catch (Exception e)
    {
      // 其他异常同样不能让它逃逸，避免服务崩溃拖垮整个应用。
      Log.w(TAG,"startForeground 失败，降级为普通通知。" + e.getMessage());
    }
		
    return START_STICKY; //被杀死时，自动重启。
  } //public int onStartCommand(Intent intent, int flags, int startId)

  private void showNotification(String contentText)
  {
    // In this sample, we'll use the same text for the ticker and the expanded notification
    CharSequence text = getText(R.string.app_name);

    // The PendingIntent to launch our activity if the user selects this notification
    // PendingIntent contentIntent = PendingIntent.getActivity(this, 0, new Intent(this, LauncherActivity.class), 0);
    PendingIntent contentIntent = PendingIntent.getActivity(this, 0, new Intent(this, LauncherActivity.class), PendingIntent.FLAG_IMMUTABLE);

    String downloadingText="Downloading " + contentText; // 构造字符串，正在下载。陈欣。

    Notification.Builder notificationBuilder= new Notification.Builder(this);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) // NotificationChannel
    {
      NotificationChannel chan = new NotificationChannel( "#include", "My Foreground Service", NotificationManager.IMPORTANCE_LOW);
              
      mNM.createNotificationChannel(chan);
      notificationBuilder.setChannelId("#include");
    } //if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) //动态权限

    // Set the info for the views that show in the notification panel.
    
    Notification notification = notificationBuilder
      .setSmallIcon(R.drawable.ic_launcher)  // the status icon
      .setTicker(text)  // the status text
      .setWhen(System.currentTimeMillis())  // the time stamp
      .setContentTitle(getText(R.string.app_name))  // the label of the entry
      .setContentText(downloadingText)  // the contents of the entry
      .setContentIntent(contentIntent)  // The intent to send when the entry is clicked
      .setPriority(Notification.PRIORITY_HIGH)   // heads-up
      .build();

    continiusNotification=notification; //记录通知

    // Send the notification.
    mNM.notify(NOTIFICATION, notification);
  }

  /**
  * Main initialization of the input method component.  Be sure to call
  * to super class.
  *\/
  @Override
  public void onCreate()
  {
    super.onCreate(); //创建超类。

    mNM = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
	} //public void onCreate()
}
