package app.isol.dump;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.*;
import android.widget.LinearLayout;

/** The content layer above a sliding selection. Only text actually covered by
 * the moving pill uses the accent, even during interrupted cross-track transitions. */
final class LensLabels extends LinearLayout {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private View pill;
    private final OnLayoutChangeListener resized=(v,l,t,r,b,ol,ot,or,ob)->invalidate();
    LensLabels(MainActivity a){
        super(a);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);
        ink.setColor(a.ACCENT);ink.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
    }
    void accent(int color){ink.setColor(color);invalidate();}
    protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        pill=((ViewGroup)getParent()).getChildAt(0);pill.addOnLayoutChangeListener(resized);
    }
    // These labels belong to the segmented controls in the editor, inbox,
    // week strip and settings. The navigation bar also handles horizontal drags.
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(!(getParent() instanceof GlassTabs)&&pill!=null&&pill.getBackground() instanceof GlassSurface){
            GlassSurface lens=(GlassSurface)pill.getBackground();
            int action=e.getActionMasked();
            float x=e.getX()+getLeft()-pill.getX();
            if(action==MotionEvent.ACTION_DOWN&&x>=0&&x<=pill.getWidth()){
                lens.focus(2*x/Math.max(1,pill.getWidth())-1);
                lens.contact(true);
            }
            if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP
                ||action==MotionEvent.ACTION_POINTER_DOWN)lens.contact(false);
        }
        return super.dispatchTouchEvent(e);
    }
    @Override protected boolean drawChild(Canvas c,View child,long time){
        if(!(getParent() instanceof GlassTabs)||pill==null)return super.drawChild(c,child,time);
        float distance=Math.abs(child.getLeft()+child.getWidth()*.5f+getLeft()-pill.getX()-pill.getWidth()*.5f);
        float lift=((GlassSurface)pill.getBackground()).lift();
        float magnify=1+.095f*lift*Impact.smooth(1-distance/Math.max(1,pill.getWidth()));
        if(magnify==1)return super.drawChild(c,child,time);
        int save=c.save();
        c.scale(magnify,magnify,child.getLeft()+child.getWidth()*.5f,child.getTop()+child.getHeight()*.5f);
        boolean result=super.drawChild(c,child,time);
        c.restoreToCount(save);
        return result;
    }
    protected void onDetachedFromWindow(){
        if(pill!=null&&pill.getTag() instanceof ValueAnimator)((ValueAnimator)pill.getTag()).cancel();
        if(pill!=null)pill.removeOnLayoutChangeListener(resized);
        if(!(getParent() instanceof GlassTabs)&&pill!=null&&pill.getBackground() instanceof GlassSurface){
            GlassSurface lens=(GlassSurface)pill.getBackground();
            lens.contact(false);lens.jumpToCurrentState();
        }
        pill=null;super.onDetachedFromWindow();
    }
    protected void dispatchDraw(Canvas c){
        if(pill==null||pill.getWidth()<1){super.dispatchDraw(c);return;}
        float x=pill.getX()-getLeft()+pill.getWidth()*.5f;
        float y=pill.getY()-getTop()+pill.getHeight()*.5f;
        float rx=pill.getWidth()*pill.getScaleX()*.5f,ry=pill.getHeight()*pill.getScaleY()*.5f;
        int layer=c.saveLayer(0,0,getWidth(),getHeight(),null);
        super.dispatchDraw(c);
        float radius=Math.min(rx,ry);
        c.drawRoundRect(x-rx,y-ry,x+rx,y+ry,radius,radius,ink);
        c.restoreToCount(layer);
    }
}
