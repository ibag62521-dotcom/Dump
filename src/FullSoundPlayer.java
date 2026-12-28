package app.isol.dump;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.util.function.BooleanSupplier;

/** Per-player gain; never changes Android's alarm or media stream volume. */
final class FullSoundPlayer {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private final Runnable timeout=this::stop;
    void play(Context context,Reminder rule,int maxMillis,Runnable failed){play(context,rule,maxMillis,()->true,()->{},failed);}
    void play(Context context,Reminder rule,int maxMillis,BooleanSupplier canStart,Runnable started,Runnable failed){
        stop();
        if(!rule.fullSoundEnabled())return;
        MediaPlayer p=new MediaPlayer();player=p;
        try{
            p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            p.setDataSource(context,Alerts.fullSound(rule));
            float gain=rule.fullVolume/100f;p.setVolume(gain,gain);
            p.setOnPreparedListener(ready->{
                if(player!=ready)return;
                if(!canStart.getAsBoolean()){stop();return;}
                try{ready.start();started.run();Log.i("DumpFullSound","Playback started at "+rule.fullVolume+" percent");}
                catch(RuntimeException e){stop();if(failed!=null)failed.run();}
            });
            p.setOnCompletionListener(done->{if(player==done)stop();});
            p.setOnErrorListener((bad,what,extra)->{if(player==bad){stop();if(failed!=null)failed.run();}return true;});
            handler.postDelayed(timeout,maxMillis);
            p.prepareAsync();
        }catch(Exception e){stop();if(failed!=null)failed.run();}
    }
    void stop(){
        handler.removeCallbacks(timeout);MediaPlayer p=player;player=null;
        if(p!=null){try{p.release();}catch(RuntimeException ignored){}}
    }
}
