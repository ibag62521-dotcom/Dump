package app.isol.dump;

import android.view.*;
import android.widget.FrameLayout;

/** Leave ordinary taps and accessibility clicks to the four tab buttons.
 * Only a horizontal drag starting on the selected lens previews a switch. */
final class GlassTabs extends FrameLayout {
    private final MainActivity a;
    private final int slop;
    private boolean armed,dragging;
    private float downX,downY,start;

    GlassTabs(MainActivity host){
        super(host);a=host;
        slop=ViewConfiguration.get(host).getScaledTouchSlop();
    }
    private GlassSurface lens(){return (GlassSurface)a.indicator.getBackground();}
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            float x=e.getX()-a.indicator.getX();
            if(x>=0&&x<=a.indicator.getWidth()){
                lens().focus(2*x/Math.max(1,a.indicator.getWidth())-1);
                lens().contact(true);
            }
        }
        boolean handled=super.dispatchTouchEvent(e);
        // Parent interception cancels the child. Retain pressure until the
        // actual pointer is released, including cancelled or multi-touch drags.
        if(!handled||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL
                ||action==MotionEvent.ACTION_POINTER_DOWN)lens().contact(false);
        return handled;
    }
    @Override protected void onDetachedFromWindow(){
        lens().contact(false);lens().jumpToCurrentState();super.onDetachedFromWindow();
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                dragging=false;downX=e.getX();downY=e.getY();
                start=a.indicator.getTranslationX();
                armed=downX>=a.indicator.getX()&&downX<=a.indicator.getX()+a.indicator.getWidth()
                    &&(a.glide==null||!a.glide.isRunning());
                break;
            case MotionEvent.ACTION_MOVE:
                if(!armed)break;
                float dx=Math.abs(e.getX()-downX),dy=Math.abs(e.getY()-downY);
                if(dy>slop&&dy>dx){armed=false;lens().contact(false);}
                else if(dx>slop&&dx>dy){
                    dragging=true;armed=false;
                    preview(e.getX());return true;
                }
                break;
            default:armed=false;
        }
        return false;
    }
    private int limit(){
        return getWidth()-getPaddingLeft()-getPaddingRight()-a.indicator.getWidth();
    }
    private float preview(float finger){
        int width=a.indicator.getWidth(),end=limit();
        float x=Math.max(0,Math.min(end,start+finger-downX));
        float strain=Math.min(1,Math.abs(x-start)/Math.max(1,width));
        float direction=Math.signum(x-start);
        lens().focus(2*(finger-getPaddingLeft()-x)/Math.max(1,width)-1+direction*strain*.36f);
        a.positionTab(x,Impact.lensScale(x,width,end,1+.105f*strain),
            1-.045f*strain,direction*strain*.55f);
        return x;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!dragging)return super.onTouchEvent(e);
        int kind=e.getActionMasked();
        if(kind==MotionEvent.ACTION_MOVE)preview(e.getX());
        else if(kind==MotionEvent.ACTION_UP||kind==MotionEvent.ACTION_CANCEL
                ||kind==MotionEvent.ACTION_POINTER_DOWN){
            dragging=false;
            int next=a.tab;
            if(kind==MotionEvent.ACTION_UP&&limit()>0&&e.getY()>=-slop&&e.getY()<=getHeight()+slop)
                next=Math.round(3*preview(e.getX())/limit());
            if(next==a.tab)a.moveTab(true);
            else a.selectTab(next);
        }
        return true;
    }
}
