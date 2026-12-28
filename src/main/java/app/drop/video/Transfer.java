package app.drop.video;

import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.provider.MediaStore;
import com.yausername.youtubedl_android.*;
import com.yausername.ffmpeg.FFmpeg;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.*;

public final class Transfer extends Service {
    private final ExecutorService queue=Executors.newSingleThreadExecutor();
    private NotificationManager manager;
    private static final String CHANNEL="downloads";
    private static final int ACTIVE=1;
    private long lastUpdate;

    public IBinder onBind(Intent intent){return null;}
    public void onCreate(){
        super.onCreate();
        manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Downloads",NotificationManager.IMPORTANCE_LOW));
    }
    private Notification notice(String title,String text,int percent){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS),PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(percent==-2?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_sys_download)
            .setContentTitle(title).setContentText(text).setContentIntent(open)
            .setOnlyAlertOnce(true).setAutoCancel(percent==-2);
        if(percent!=-2)b.setOngoing(true).setProgress(100,Math.max(0,percent),percent<0);
        return b.build();
    }
    public int onStartCommand(Intent data,int flags,int id){
        startForeground(ACTIVE,notice("Video Downloader","Preparing download…",-1));
        queue.execute(()->{
            try{
                download(data);
            }finally{
                stopSelfResult(id);
            }
        });
        return START_NOT_STICKY;
    }
    public void onDestroy(){queue.shutdownNow();super.onDestroy();}
    public void onTimeout(int id,int type){stopSelf();}
    private void download(Intent data){
        String format=data.getStringExtra("format");
        boolean audio=data.getBooleanExtra("audio",false);
        String url=data.getStringExtra("url");
        YoutubeDL engine=YoutubeDL.getInstance();
        String tag=UUID.randomUUID().toString();
        File dir=new File(getCacheDir(),UUID.randomUUID().toString());
        try{
            engine.init(this); FFmpeg.getInstance().init(this);
            if(!dir.mkdir())throw new IOException();
            YoutubeDLRequest r=Main.request(url).addOption("-f",format).addOption("--newline")
                .addOption("-o",new File(dir,"%(title).90B [%(id)s].%(ext)s").getPath());
            if(audio)r.addOption("-x").addOption("--audio-format","mp3");
            engine.execute(r,null,false,(percent,eta,line)->{
                long now=SystemClock.elapsedRealtime();
                if(percent>=0 && now-lastUpdate>500){
                    lastUpdate=now;
                    int progress=Math.round(percent);
                    manager.notify(ACTIVE,notice(audio?"Downloading audio":"Downloading video",progress+"%",progress));
                }
                return kotlin.Unit.INSTANCE;
            });
            File[] files=dir.listFiles(File::isFile);
            if(files==null || files.length!=1)throw new IOException();
            File file=files[0];
            publish(file);
            manager.notify(tag,2,notice("Download complete",file.getName(),-2));
        }catch(Exception e){
            manager.notify(tag,2,notice("Download failed","Check storage and connection, then share again.",-2));
        }
        finally{
            File[] files=dir.listFiles();
            if(files!=null)for(File file:files)file.delete();
            dir.delete();
        }
    }
    void publish(File file)throws IOException{
        ContentResolver resolver=getContentResolver();
        ContentValues values=new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME,file.getName());
        values.put(MediaStore.Downloads.RELATIVE_PATH,"Download/Video Downloader");
        values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri item=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
        if(item==null)throw new IOException();
        try{
            try(InputStream in=new FileInputStream(file); OutputStream out=resolver.openOutputStream(item)){
                byte[] buf=new byte[65536]; int n;
                while((n=in.read(buf))!=-1)out.write(buf,0,n);
            }
            values.clear();values.put(MediaStore.Downloads.IS_PENDING,0);
            if(resolver.update(item,values,null,null)!=1)throw new IOException();
        }catch(Exception e){resolver.delete(item,null,null);throw e;}
    }
}
