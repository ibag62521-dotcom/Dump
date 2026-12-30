package app.isol.dump;

import android.animation.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import static app.isol.dump.MainActivity.*;

/** Controls shared by the default and per-record reminder editors. */
final class AlertControls {
    private AlertControls(){}

    static final class Toggle extends CompoundButton {
        private final MainActivity host;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final GlassSurface thumb;
        private float position;
        private ValueAnimator slide;

        Toggle(MainActivity a,String label,boolean initial,Consumer<Boolean> change){
            super(a);host=a;thumb=GlassSurface.tinted(a,15,false,WHITE);thumb.onLift(this::invalidate);
            setWillNotDraw(false);setButtonDrawable(null);setBackground(null);setPadding(0,0,0,0);
            setContentDescription(label);setFocusable(true);setClickable(true);
            setChecked(initial);position=initial?1:0;
            setOnCheckedChangeListener((v,on)->{
                if(slide!=null)slide.cancel();
                float target=on?1:0;
                if(ValueAnimator.areAnimatorsEnabled()){
                    slide=ValueAnimator.ofFloat(position,target);
                    slide.setDuration(200);slide.setInterpolator(ease);
                    slide.addUpdateListener(m->{position=(float)m.getAnimatedValue();invalidate();});
                    slide.start();
                }else{position=target;invalidate();}
                change.accept(on);
            });
        }
        @Override protected void drawableStateChanged(){
            super.drawableStateChanged();
            if(thumb!=null)thumb.contact(isPressed());
        }
        @Override public CharSequence getAccessibilityClassName(){return Switch.class.getName();}
        @Override protected void onDraw(Canvas canvas){
            float x=getWidth()*.5f,y=getHeight()*.5f,w=host.dp(23),h=host.dp(13);
            int off=Palette.alpha(host.MUTED,90),on=host.dark?host.ACCENT:host.FILL;
            paint.setColor(Palette.alpha(Palette.blend(off,on,position),90+Math.round(165*position)));
            canvas.drawRoundRect(x-w,y-h,x+w,y+h,h,h,paint);
            int radius=Math.round(h)-host.dp(2);
            int center=Math.round(x+(position*2-1)*(w-h));
            int extend=Math.round(host.dp(2)*Math.max(thumb.lift(),4*position*(1-position)));
            int left=Math.max(Math.round(x-w)+host.dp(2),center-radius-extend);
            int right=Math.min(Math.round(x+w)-host.dp(2),center+radius+extend);
            int top=Math.round(y)-radius,bottom=top+2*radius;
            paint.setColor(0x26000000);
            canvas.drawRoundRect(left,top+host.dp(1),right,bottom+host.dp(1),radius,radius,paint);
            thumb.setBounds(left,top,right,bottom);thumb.draw(canvas);
        }
    }

    static void modes(MainActivity a,LinearLayout parent,int selected,IntConsumer change){
        LinearLayout tiles=a.box(true);tiles.setBackground(a.lens(24,false));a.pad(tiles,4,4);
        tiles.setContentDescription("알림 표시 방식");
        String[] icons={"조용히","알림 설정","팝업","전체 화면"};
        for(int n=0;n<4;n++){
            final int mode=n;
            boolean on=selected==mode;
            if(n!=0)tiles.addView(new Space(a),a.lp(a.dp(2),1));
            LinearLayout tile=a.box(false);tile.setGravity(Gravity.CENTER);
            tile.setMinimumHeight(a.dp(80));a.pad(tile,2,8);
            tile.setBackground(on?a.selectedGlass(21):null);tile.setSelected(on);
            int color=on?a.ACCENT:a.INK;
            tile.addView(new Art.Symbol(a,icons[n],color),a.lp(a.dp(30),a.dp(30)));
            a.gap(tile,7);
            TextView title=a.text(Reminder.modes[n],14,color,true);
            title.setGravity(Gravity.CENTER);tile.addView(title,a.lp(MATCH,WRAP));
            a.tap(tile,()->{if(selected!=mode)change.accept(mode);});
            tiles.addView(tile,a.flex());
        }
        // Bound the row by its tallest label, even with a large system font.
        parent.addView(tiles,a.lp(MATCH,WRAP));
    }

    static final class Card {
        final MainActivity a;
        final LinearLayout content,head;
        final TextView detail;
        final View arrow;
        private float fraction;
        private ValueAnimator anim;

        Card(MainActivity host,LinearLayout parent,String icon,String name,String summary,boolean open,Runnable toggle){
            a=host;a.gap(parent,13);
            LinearLayout wrap=a.box(false);wrap.setBackground(a.surface(20));a.pad(wrap,13,3);
            parent.addView(wrap,a.lp(MATCH,WRAP));
            head=a.box(true);head.setMinimumHeight(a.dp(47));a.pad(head,1,7);
            head.addView(new Art.Symbol(a,icon,a.ACCENT),a.lp(a.dp(23),a.dp(23)));
            head.addView(new Space(a),a.lp(a.dp(10),1));
            LinearLayout words=a.box(false);
            words.addView(a.text(name,17,a.INK,true),a.lp(MATCH,WRAP));
            detail=a.text(summary,14,a.MUTED,false);
            detail.setPadding(0,a.dp(3),0,0);words.addView(detail,a.lp(MATCH,WRAP));
            head.addView(words,a.flex());
            arrow=new Art.Symbol(a,"펼침",a.INK);
            head.addView(arrow,a.lp(a.dp(20),a.dp(20)));
            a.tap(head,toggle);wrap.addView(head,a.lp(MATCH,WRAP));
            content=a.box(false);content.setPadding(a.dp(7),0,a.dp(3),a.dp(6));
            wrap.addView(content,a.lp(MATCH,WRAP));
            fraction=open?1:0;settle(open);
        }
        private void settle(boolean open){
            detail.setVisibility(open?View.GONE:View.VISIBLE);
            content.setVisibility(open?View.VISIBLE:View.GONE);
            arrow.setContentDescription(open?"접기":"펼치기");arrow.setRotation(open?180:0);
            detail.getLayoutParams().height=WRAP;content.getLayoutParams().height=WRAP;
            detail.setAlpha(1);content.setAlpha(1);content.requestLayout();detail.requestLayout();
        }
        private int height(View v,int width){
            v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            return v.getMeasuredHeight();
        }
        void expand(boolean open){
            float end=open?1:0;
            if(anim!=null){anim.removeAllListeners();anim.cancel();anim=null;}
            if(!ValueAnimator.areAnimatorsEnabled()||head.getWidth()==0||fraction==end){
                fraction=end;settle(open);return;
            }
            content.setVisibility(View.VISIBLE);detail.setVisibility(View.VISIBLE);
            int tall=height(content,head.getWidth()),small=height(detail,((View)detail.getParent()).getWidth());
            anim=ValueAnimator.ofFloat(fraction,end);
            anim.setDuration(270);anim.setInterpolator(ease);
            anim.addUpdateListener(v->{
                fraction=(float)v.getAnimatedValue();
                arrow.setRotation(180*fraction);
                content.getLayoutParams().height=Math.round(tall*fraction);
                detail.getLayoutParams().height=Math.round(small*(1-fraction));
                content.setAlpha(fraction);detail.setAlpha(1-fraction);
                content.requestLayout();detail.requestLayout();
            });
            anim.addListener(new AnimatorListenerAdapter(){
                public void onAnimationEnd(Animator animation){settle(open);anim=null;}
            });
            anim.start();
        }
    }
}
