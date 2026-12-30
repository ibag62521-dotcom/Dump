package app.isol.dump;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import static app.isol.dump.MainActivity.*;

final class Appearance {
    private final MainActivity a;
    private final Dialog dialog;
    private int mode;
    private Palette color;
    private final TextView[] modes=new TextView[3];
    private final View[] marks=new View[Palette.ALL.length];
    private final TextView[] labels=new TextView[Palette.ALL.length];
    private final View[] samples=new View[Palette.ALL.length];
    private final TextView apply;
    private final View pill;
    private final LinearLayout options;

    Appearance(MainActivity host){
        a=host;mode=a.theme;color=a.colors;
        LinearLayout content=a.box(false),header=a.box(true);
        header.addView(a.text("화면 설정",23,a.INK,true),a.flex());
        content.addView(header,a.lp(MATCH,WRAP));a.gap(content,14);
        dialog=a.sheet(content);
        header.addView(a.icon("닫기",a.MUTED,23,dialog::dismiss),a.lp(a.dp(46),a.dp(46)));
        TextView modeLabel=a.text("화면 모드",16,a.MUTED,true);a.pad(modeLabel,5,0);
        content.addView(modeLabel,a.lp(MATCH,WRAP));a.gap(content,9);
        FrameLayout track=new FrameLayout(a);track.setBackground(a.track());a.pad(track,3,3);track.setClipToOutline(true);
        pill=new View(a);track.addView(pill,new FrameLayout.LayoutParams(1,MATCH));
        options=new LensLabels(a);track.addView(options,new FrameLayout.LayoutParams(MATCH,WRAP));
        String[] names={"기기 설정","라이트","다크"};
        for(int i=0;i<names.length;i++){
            int index=i;
            TextView button=modes[i]=a.action(names[i],a.MUTED,()->{
                if(mode==index)return;
                mode=index;refresh(true);align(true);
            });
            button.setTextSize(15);button.setMinHeight(a.dp(44));a.pad(button,2,6);
            options.addView(button,a.flex());
        }
        options.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)align(false);});
        content.addView(track,a.lp(MATCH,WRAP));a.gap(content,23);
        TextView caption=a.text("테마 색상",17,a.INK,true);a.pad(caption,5,0);
        content.addView(caption,a.lp(MATCH,WRAP));a.gap(content,10);
        LinearLayout grid=a.group(content);a.pad(grid,6,9);
        for(int start=0;start<Palette.ALL.length;start+=4){
            LinearLayout line=a.box(true);
            for(int i=start;i<Math.min(start+4,Palette.ALL.length);i++){
                Palette p=Palette.ALL[i];
                LinearLayout tile=a.box(false);a.pad(tile,4,5);
                FrameLayout swatch=new FrameLayout(a);
                samples[i]=swatch;
                FrameLayout selected=new FrameLayout(a);
                selected.setBackground(a.tintedGlass(0x26000000,18));
                selected.addView(new Art.Symbol(a,"완료",WHITE),new FrameLayout.LayoutParams(a.dp(18),a.dp(18),Gravity.CENTER));
                swatch.addView(selected,new FrameLayout.LayoutParams(a.dp(29),a.dp(29),Gravity.CENTER));
                marks[i]=selected;
                tile.addView(swatch,a.lp(a.dp(50),a.dp(50)));a.gap(tile,7);
                TextView name=labels[i]=a.text(p.name,14,a.INK,true);name.setGravity(Gravity.CENTER);
                tile.addView(name,a.lp(MATCH,WRAP));
                a.tap(tile,()->{if(p!=color){color=p;refresh(true);}});
                line.addView(tile,a.flex());
            }
            grid.addView(line,a.lp(MATCH,WRAP));if(start==0)a.gap(grid,7);
        }
        a.gap(content,10);
        apply=a.action("적용",WHITE,this::save);
        content.addView(apply,a.lp(MATCH,WRAP));
        refresh(false);
    }
    private void align(boolean animate){
        View target=modes[mode];
        if(target.getWidth()==0)return;
        if(pill.getLayoutParams().width!=target.getWidth()){
            pill.getLayoutParams().width=target.getWidth();pill.requestLayout();
        }
        if(animate)a.slideLens(pill,options,target.getLeft(),options.getWidth()-target.getWidth());
        else{
            if(pill.getTag() instanceof android.animation.ValueAnimator)((android.animation.ValueAnimator)pill.getTag()).cancel();
            pill.setTranslationX(target.getLeft());pill.setScaleX(1);pill.setScaleY(1);options.invalidate();
        }
    }
    private void refresh(boolean animate){
        boolean night=a.night(mode);
        int fill=color.solid(night);
        pill.setBackground(new GlassSurface(a,24,true,color));
        ((LensLabels)options).accent(color.accent(a.dark));
        for(int i=0;i<modes.length;i++){
            modes[i].setSelected(i==mode);
        }
        if(!animate)align(false);
        for(int i=0;i<marks.length;i++){
            boolean on=Palette.ALL[i]==color;
            Palette tone=Palette.ALL[i];
            android.graphics.drawable.GradientDrawable swatch=a.round(on?tone.solid(night):Palette.blend(tone.fill,tone.bright,night?.68f:.3f),26);
            if(on)swatch.setStroke(a.dp(2),tone.accent(a.dark));
            samples[i].setBackground(swatch);
            View check=marks[i];
            boolean changed=on&&check.getVisibility()!=View.VISIBLE;
            if(!on)check.animate().cancel();
            check.setVisibility(on?View.VISIBLE:View.INVISIBLE);
            ((View)labels[i].getParent()).setSelected(on);
            labels[i].setTextColor(on?color.accent(a.dark):a.MUTED);
            if(animate&&changed)a.enter(check,3);
        }
        apply.setBackground(a.tintedGlass(fill,26));
    }
    private void save(){
        if(color!=a.colors||mode!=a.theme){
            a.getPreferences(0).edit().putInt("appearance",mode).putString("palette",color.key).apply();
            dialog.setOnDismissListener(ignored->{if(!a.isFinishing()&&!a.isDestroyed())a.recreate();});
        }
        dialog.dismiss();
    }
}
