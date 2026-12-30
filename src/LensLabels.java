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
    protected void onDetachedFromWindow(){
        if(pill!=null&&pill.getTag() instanceof ValueAnimator)((ValueAnimator)pill.getTag()).cancel();
        if(pill!=null)pill.removeOnLayoutChangeListener(resized);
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
