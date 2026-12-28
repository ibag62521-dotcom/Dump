package app.isol.dump;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.os.Bundle;
import android.os.Build;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.*;
import android.view.animation.DecelerateInterpolator;
import java.util.function.IntFunction;

/** Five-row, optical-centred wheel with discrete values and system touch feedback. */
final class WheelPicker extends View {
    final MainActivity a;
    final String label;
    final int min,max;
    final boolean wrap,word;
    final IntFunction<String> format;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Rect bounds=new Rect();
    Runnable changed=()->{};
    int value;
    float offset,lastY,downY;
    boolean dragged;
    VelocityTracker velocity;
    ValueAnimator motion;
    long lastTick;
    WheelPicker(MainActivity host,String title,int lo,int hi,int initial,boolean loop,boolean words,IntFunction<String> text){
        super(host);a=host;label=title;min=lo;max=hi;value=initial;wrap=loop;word=words;format=text;
        setFocusable(true);setClickable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        describe();
    }
    void describe(){setContentDescription(label+" "+format.apply(value));}
    void setValue(int n){int v=Math.max(min,Math.min(max,n));if(v==value)return;value=v;offset=0;describe();invalidate();}
    float step(){return getHeight()/5f;}
    private boolean advance(int delta){
        int next=WheelValues.move(value,min,max,delta,wrap);
        if(next==value)return false;
        value=next;describe();changed.run();
        long now=SystemClock.uptimeMillis();
        if(now-lastTick>=35){
            performHapticFeedback(Build.VERSION.SDK_INT>=34?HapticFeedbackConstants.SEGMENT_TICK:HapticFeedbackConstants.CLOCK_TICK);
            playSoundEffect(SoundEffectConstants.CLICK);lastTick=now;
        }
        invalidate();return true;
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(step()<=0)return;
        for(int j=-3;j<=3;j++){
            int candidate=value+j;
            if(!wrap&&(candidate<min||candidate>max))continue;
            int n=WheelValues.move(value,min,max,j,wrap);
            String text=format.apply(n);
            float center=getHeight()/2f+j*step()+offset;
            float distance=Math.abs(center-getHeight()/2f)/step();
            if(distance>2.7f)continue;
            float selected=Math.max(0,1-distance);
            float sp=(word?19f:23f)+(word?4f:5f)*selected;
            paint.setTextSize(sp*getResources().getDisplayMetrics().scaledDensity);
            paint.setTypeface(selected>.6f?android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.BOLD):a.bodyFont);
            paint.setColor(distance<.5f?a.INK:a.MUTED);
            paint.setAlpha((int)(255*Math.max(.16f,1-distance*.32f)));
            paint.getTextBounds(text,0,text.length(),bounds);
            c.drawText(text,getWidth()/2f-(bounds.left+bounds.right)/2f,center-(bounds.top+bounds.bottom)/2f,paint);
        }
    }
    private void apply(float dy){
        offset+=dy;
        float s=step();
        if(s<=0)return;
        while(offset>s/2){offset-=s;if(!advance(-1)){offset=0;break;}}
        while(offset<-s/2){offset+=s;if(!advance(1)){offset=0;break;}}
        if(!wrap&&((value==min&&offset>0)||(value==max&&offset<0)))offset*=.32f;
        invalidate();
    }
    private void cancelMotion(){if(motion!=null){motion.cancel();motion=null;}}
    private void settle(float speed){
        cancelMotion();
        // A bounded inertial glide, then a short snap to the selected centre.
        float travel=Math.max(-step()*6,Math.min(step()*6,speed*.075f));
        if(!android.animation.ValueAnimator.areAnimatorsEnabled()){offset=0;invalidate();return;}
        if(Math.abs(travel)>step()*.7f){
            motion=ValueAnimator.ofFloat(0,travel);
            final float[] prev={0};
            motion.setDuration(250);motion.setInterpolator(new DecelerateInterpolator());
            motion.addUpdateListener(v->{float x=(float)v.getAnimatedValue();apply(x-prev[0]);prev[0]=x;});
            motion.addListener(new android.animation.AnimatorListenerAdapter(){
                boolean canceled;
                @Override public void onAnimationCancel(android.animation.Animator a){canceled=true;}
                @Override public void onAnimationEnd(android.animation.Animator a){if(!canceled)snap();}
            });motion.start();
        }else snap();
    }
    private void snap(){
        motion=ValueAnimator.ofFloat(offset,0);
        motion.setDuration(135);motion.setInterpolator(new DecelerateInterpolator());
        motion.addUpdateListener(v->{offset=(float)v.getAnimatedValue();invalidate();});motion.start();
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                cancelMotion();getParent().requestDisallowInterceptTouchEvent(true);
                if(velocity!=null)velocity.recycle();velocity=VelocityTracker.obtain();velocity.addMovement(event);
                downY=lastY=event.getY();dragged=false;return true;
            case MotionEvent.ACTION_MOVE:
                if(velocity!=null)velocity.addMovement(event);
                if(Math.abs(event.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())dragged=true;
                if(dragged){apply(event.getY()-lastY);lastY=event.getY();}
                return true;
            case MotionEvent.ACTION_UP:
                float speed=0;
                if(velocity!=null){velocity.addMovement(event);velocity.computeCurrentVelocity(1000);speed=velocity.getYVelocity();velocity.recycle();velocity=null;}
                if(!dragged){int steps=Math.round((event.getY()-getHeight()/2f)/step());for(int j=0;j<Math.abs(steps);j++)advance(Integer.signum(steps));performClick();}
                settle(dragged?speed:0);getParent().requestDisallowInterceptTouchEvent(false);return true;
            case MotionEvent.ACTION_CANCEL:
                if(velocity!=null){velocity.recycle();velocity=null;}settle(0);getParent().requestDisallowInterceptTouchEvent(false);return true;
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN){cancelMotion();offset=0;advance(key==KeyEvent.KEYCODE_DPAD_UP?-1:1);return true;}
        return super.onKeyDown(key,e);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.NumberPicker");info.setScrollable(true);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,min,max,value));
        if(wrap||value<max)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if(wrap||value>min)info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){
            cancelMotion();offset=0;return advance(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?1:-1);
        }
        return super.performAccessibilityAction(action,args);
    }
    @Override protected void onDetachedFromWindow(){cancelMotion();if(velocity!=null){velocity.recycle();velocity=null;}super.onDetachedFromWindow();}
}
