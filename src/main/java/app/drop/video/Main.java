package app.drop.video;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import com.yausername.youtubedl_android.*;
import com.yausername.ffmpeg.FFmpeg;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;

public class Main extends Activity {
    static final int WHITE=0xfff4f4ef, BLACK=0xff101010, RED=0xffff4037, GREY=0xffadadad, PANEL=0xff242424;
    LinearLayout page;
    ScrollView scroll;
    String url;
    YoutubeDL engine=YoutubeDL.getInstance();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }
    void add(View v,int top,int height){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?-2:dp(height));
        p.topMargin=dp(top); page.addView(v,p);
    }
    TextView label(String s,int size,int color,int gap){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(size<=13){t.setTypeface(Typeface.MONOSPACE); t.setLetterSpacing(.05f);}
        add(t,gap,-1);return t;
    }
    void button(String s,int bg,Runnable action){
        TextView t=label(s,16,bg==WHITE?BLACK:Color.WHITE,12);
        t.setGravity(Gravity.CENTER); t.setMinHeight(dp(60)); t.setPadding(dp(16),dp(12),dp(16),dp(12));
        t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44999999),shape(bg,32),null));
        t.setOnClickListener(v->action.run());
    }
    void header(String section){
        page.removeAllViews(); scroll.scrollTo(0,0);
        label("●   VIDEO DOWNLOADER",12,RED,4);
        if(this instanceof Share){
            TextView close=label("Close",14,WHITE,0);
            close.setOnClickListener(v->finish());
            close.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            close.setMinHeight(dp(44));
        }else{
            View dots=new View(this){
                protected void onDraw(Canvas c){
                    Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
                    for(int x=0;x<31;x++)for(int y=0;y<7;y++){
                        boolean arrow=(x==15 && y<=5)||(y>=2 && y<=5 && Math.abs(x-15)==5-y);
                        paint.setColor(arrow?RED:0xff383838);
                        c.drawCircle((x+.5f)*getWidth()/31,(y+.5f)*getHeight()/7,dp(3),paint);
                    }
                }
            };
            add(dots,20,72);
        }
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        scroll=new ScrollView(this){
            protected void onMeasure(int w,int h){
                if(Main.this instanceof Share){
                    int limit=(int)(getResources().getDisplayMetrics().heightPixels*.72);
                    h=MeasureSpec.makeMeasureSpec(Math.min(limit,MeasureSpec.getSize(h)),MeasureSpec.AT_MOST);
                }
                super.onMeasure(w,h);
            }
        };scroll.setBackgroundColor(BLACK);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22),dp(24),dp(22),dp(40));scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;
        });
        if(this instanceof Share){
            scroll.setOnApplyWindowInsetsListener(null);
            scroll.setBackground(shape(BLACK,26));
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            getWindow().setGravity(Gravity.BOTTOM);
            setFinishOnTouchOutside(true);
        }
        setContentView(scroll);
        if(this instanceof Share){
            getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        CharSequence shared=getIntent().getCharSequenceExtra(Intent.EXTRA_TEXT);
        if(shared!=null) check(shared.toString()); else home("");
    }
    void home(String error){
        if(this instanceof Share){
            header("LINK");
            label(error.isEmpty()?"Share a video link to continue.":error,17,WHITE,8);
            return;
        }
        header("VIDEO DOWNLOADER");
        label("Save a video",32,WHITE,24);
        label("Share a video from YouTube, Instagram or Facebook and choose Video Downloader.",16,GREY,10);
        EditText field=new EditText(this); field.setSingleLine(); field.setHint("Paste video link");
        field.setTextColor(WHITE);field.setHintTextColor(GREY);field.setBackground(shape(PANEL,18));
        field.setPadding(dp(18),0,dp(18),0);add(field,26,62);
        if(!error.isEmpty())label(error,15,RED,12);
        button("Show options   →",WHITE,()->check(field.getText().toString()));
        button("Open downloads",PANEL,()->startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)));
        button("Update downloader",BLACK,this::update);
        label("Only save videos you have permission to download.",14,GREY,26);
    }
    void update(){
        busy("Updating yt-dlp…");
        new Thread(()->{
            String message;
            try{
                engine.init(getApplicationContext());
                engine.updateYoutubeDL(getApplicationContext(),YoutubeDL.UpdateChannel._STABLE);
                message="Downloader is up to date";
            }catch(Exception e){message="Update failed. Check your connection.";}
            String result=message;
            runOnUiThread(()->{
                home("");
                Toast.makeText(this,result,Toast.LENGTH_LONG).show();
            });
        }).start();
    }
    static YoutubeDLRequest request(String url){
        return new YoutubeDLRequest(url).addOption("--no-playlist").addOption("--playlist-items","1").addOption("--socket-timeout","20");
    }
    TextView busy(String title){
        header("IN PROGRESS");label(title,28,WHITE,28);
        add(new ProgressBar(this),30,48);
        TextView status=label("Please wait…",14,GREY,16);status.setGravity(Gravity.CENTER);return status;
    }
    void check(String input){
        Matcher m=Pattern.compile("https?://[^\\s<>]+",Pattern.CASE_INSENSITIVE).matcher(input);
        while(m.find()){
            String candidate=m.group().replaceAll("[.,!?)]+$","");
            String host=Uri.parse(candidate).getHost();
            if(host==null || !host.toLowerCase(Locale.ROOT).matches("([a-z0-9-]+\\.)*(youtube\\.com|youtu\\.be|instagram\\.com|facebook\\.com|fb\\.watch|fb\\.com)")) continue;
            url=candidate;
            busy("Checking video…");
            new Thread(()->{
                try{
                    engine.init(getApplicationContext()); FFmpeg.getInstance().init(getApplicationContext());
                    JSONObject info=new JSONObject(engine.execute(request(url).addOption("-j")).getOut());
                    TreeSet<Integer> heights=new TreeSet<>(Collections.reverseOrder());
                    JSONArray formats=info.getJSONArray("formats");
                    boolean audio=false;
                    for(int i=0;i<formats.length();i++){
                        JSONObject f=formats.getJSONObject(i);
                        if(f.optBoolean("has_drm"))continue;
                        if(!"none".equals(f.optString("acodec")))audio=true;
                        if(f.optInt("height")>0 && !"none".equals(f.optString("vcodec"))) heights.add(f.optInt("height"));
                    }
                    boolean sound=audio;
                    runOnUiThread(()->options(info,heights,sound));
                }catch(Exception e){failure("Couldn’t read this video. Check your connection and try a public video.");}
            }).start();return;
        }
        home("Enter a YouTube, Facebook or Instagram link.");
    }
    void failure(String message){
        runOnUiThread(()->{
            header("TRY AGAIN");label(message,21,WHITE,28);
            button("Retry",WHITE,()->check(url));if(!(this instanceof Share))button("New link",PANEL,()->home(""));
        });
    }
    void options(JSONObject info,Set<Integer> heights,boolean audio){
        header("DOWNLOAD OPTIONS");
        label(Uri.parse(url).getHost().toUpperCase(Locale.ROOT),12,GREY,22);
        label(info.optString("title","Video"),24,WHITE,8).setMaxLines(3);
        label("SAVE TO    /    Downloads/Video Downloader",12,GREY,20);
        button("↓    Best available video",WHITE,()->save("bv*+ba/b/bv",false));
        for(int h:heights){
            String filter="[height="+h+"]";
            button("↓    "+h+"p     ·     Video",PANEL,()->save("bv*"+filter+"+ba/b"+filter+"/bv"+filter,false));
        }
        if(audio)button("↓    Audio only     ·     MP3",PANEL,()->save("ba/b",true));
        if(!(this instanceof Share))button("New link",BLACK,()->home(""));
    }
    private Intent pending;
    void save(String format,boolean audio){
        if(pending!=null)return;
        pending=new Intent(this,Transfer.class).putExtra("url",url)
                .putExtra("format",format).putExtra("audio",audio);
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0){
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},10);
        }else launch();
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==10 && pending!=null)launch();
    }
    void launch(){
        try{
            startForegroundService(pending);
            Toast.makeText(this,"Saving to Downloads/Video Downloader",Toast.LENGTH_SHORT).show();
            if(this instanceof Share)finish(); else home("");
        }catch(RuntimeException e){failure("Couldn’t start download. Please retry.");}
        pending=null;
    }
}
