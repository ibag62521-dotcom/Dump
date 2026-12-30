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

    // Keep the same indicator and buttons attached across mode changes.
    // slideLens resumes at the current position even after a rapid second tap.
    static final class Modes extends FrameLayout {
        private final MainActivity a;
        private final LensLabels labels;
        private final View pill;
        private final LinearLayout[] tiles=new LinearLayout[Reminder.modes.length];
        private int selected;

        Modes(MainActivity host,int initial,IntConsumer change){
            super(host);a=host;selected=initial;
            setBackground(a.lens(24,false));a.pad(this,4,4);setClipToOutline(true);
            pill=new View(a);pill.setBackground(a.selectedGlass(21));
            addView(pill,new FrameLayout.LayoutParams(1,1));
            labels=new LensLabels(a);labels.setContentDescription("알림 표시 방식");
            String[] icons={"조용히","알림 설정","팝업","전체 화면"};
            for(int n=0;n<tiles.length;n++){
                final int mode=n;
                if(n!=0)labels.addView(new Space(a),a.lp(a.dp(2),1));
                LinearLayout tile=tiles[n]=a.box(false);tile.setGravity(Gravity.CENTER);
                tile.setMinimumHeight(a.dp(80));a.pad(tile,2,8);tile.setSelected(n==initial);
                tile.addView(new Art.Symbol(a,icons[n],a.INK),a.lp(a.dp(30),a.dp(30)));
                a.gap(tile,7);
                TextView title=a.text(Reminder.modes[n],14,a.INK,true);
                title.setGravity(Gravity.CENTER);tile.addView(title,a.lp(MATCH,WRAP));
                a.tap(tile,()->{
                    if(!isEnabled()||selected==mode)return;
                    tiles[selected].setSelected(false);
                    selected=mode;tile.setSelected(true);
                    align(true);change.accept(mode);
                });
                labels.addView(tile,a.flex());
            }
            labels.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                if(r-l!=or-ol||b-t!=ob-ot)align(false);
            });
            addView(labels,new FrameLayout.LayoutParams(MATCH,WRAP));
        }
        private void align(boolean animate){
            View tile=tiles[selected];
            int width=tile.getWidth(),height=labels.getHeight();
            if(width<=0||height<=0)return;
            ViewGroup.LayoutParams size=pill.getLayoutParams();
            if(size.width!=width||size.height!=height){
                size.width=width;size.height=height;pill.requestLayout();
            }
            if(animate)a.slideLens(pill,labels,tile.getLeft(),labels.getWidth()-width);
            else{
                if(pill.getTag() instanceof ValueAnimator)((ValueAnimator)pill.getTag()).cancel();
                pill.setTranslationX(tile.getLeft());pill.setScaleX(1);pill.setScaleY(1);
                ((GlassSurface)pill.getBackground()).tilt(0);labels.invalidate();
            }
        }
    }

    // Disabled ViewGroups still dispatch touches to their children. Disable
    // descendants too, including switches, seek bars and accessibility actions.
    static void enabled(View view,boolean on){
        view.setEnabled(on);
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)enabled(group.getChildAt(i),on);
        }
    }
    static void available(View view,boolean on,boolean animate){
        enabled(view,on);
        float alpha=on?1f:.48f;
        view.animate().cancel();
        if(animate&&ValueAnimator.areAnimatorsEnabled())
            view.animate().alpha(alpha).setDuration(180).setInterpolator(ease).start();
        else view.setAlpha(alpha);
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
