package app.isol.dump;

import android.animation.*;
import android.graphics.Rect;
import android.view.*;
import android.view.animation.LinearInterpolator;
import java.util.HashMap;
import java.util.Map;

// Keep motion separate from persistence. The database has already changed when a
// transition begins, and an interrupted animation never writes or deletes a row.
final class RecordMotion {
    private static void collect(ViewGroup parent,Map<Object,View> rows){
        for(int n=0;n<parent.getChildCount();n++){
            View child=parent.getChildAt(n);
            if(child.getTag() instanceof Long||child.getTag() instanceof String)
                rows.put(child.getTag(),child);
            else if(child instanceof ViewGroup)collect((ViewGroup)child,rows);
        }
    }
    private static int top(View v){
        int[] pos=new int[2];v.getLocationInWindow(pos);return pos[1];
    }
    private static void remove(MainActivity a,View row){
        Rect visible=new Rect();
        if(row==null||!row.getLocalVisibleRect(visible))return;
        int[] xy=new int[2],root=new int[2];
        row.getLocationInWindow(xy);a.root.getLocationInWindow(root);
        int x=xy[0]-root[0],y=xy[1]-root[1],w=row.getWidth(),h=row.getHeight();
        row.animate().cancel();
        ((ViewGroup)row.getParent()).removeView(row);
        a.root.getOverlay().add(row);
        row.layout(x,y,x+w,y+h);row.setClipBounds(visible);
        row.setTranslationY(0);row.setTranslationX(0);
        row.setPivotX(w*.68f);row.setPivotY(h*.5f);
        ValueAnimator out=ValueAnimator.ofFloat(0,1);
        out.setDuration(245);out.setInterpolator(new LinearInterpolator());
        out.addUpdateListener(anim->{
            float t=anim.getAnimatedFraction(),p=Impact.smooth(t);
            float stretch=Impact.stretch(t);
            row.setScaleX(1+.067f*stretch-.36f*p);
            row.setScaleY(1-.085f*stretch-.68f*p);
            row.setTranslationX(a.dp(38)*p);
            row.setAlpha(1-Impact.smooth((t-.12f)/.82f));
        });
        out.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator anim){a.root.getOverlay().remove(row);}
        });
        out.start();
    }
    static void refresh(MainActivity a,long id,boolean leaving){
        if(!ValueAnimator.areAnimatorsEnabled()){a.render(false);return;}
        Map<Object,View> before=new HashMap<>();
        Map<Object,Integer> positions=new HashMap<>();
        collect(a.body,before);
        for(Map.Entry<Object,View> entry:before.entrySet()){
            if(entry.getValue().getLocalVisibleRect(new Rect()))positions.put(entry.getKey(),top(entry.getValue()));
        }
        // The large home card and the compact rows below it have different
        // heights. Animate the card in its own slot when the next event moves up.
        View oldCard=a.homeFeed==null?null:a.homeFeed.getChildAt(0);
        boolean removingCard=leaving&&oldCard!=null&&before.get(id)==oldCard;
        if(leaving)remove(a,before.get(id));
        a.render(false);
        int generation=a.renderGeneration;
        a.body.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            public boolean onPreDraw(){
                a.body.getViewTreeObserver().removeOnPreDrawListener(this);
                if(a.renderGeneration!=generation)return true;
                Map<Object,View> after=new HashMap<>();collect(a.body,after);
                View newCard=a.homeFeed==null?null:a.homeFeed.getChildAt(0);
                for(Map.Entry<Object,View> entry:after.entrySet()){
                    View row=entry.getValue();
                    if(!row.getLocalVisibleRect(new Rect()))continue;
                    Integer prev=positions.get(entry.getKey());
                    boolean movedDown=oldCard!=null&&row!=newCard&&before.get(entry.getKey())==oldCard;
                    if((row==newCard&&removingCard)||movedDown){
                        // Leave time for the outgoing card to fade, or for the
                        // list to make room for a restored compact row.
                        row.setAlpha(0);row.setScaleX(.985f);row.setScaleY(.965f);
                        row.animate().alpha(1).scaleX(1).scaleY(1).setStartDelay(removingCard?185:150)
                            .setDuration(240).setInterpolator(MainActivity.ease)
                            .withEndAction(()->row.animate().setStartDelay(0)).start();
                    }else if(!leaving&&entry.getKey().equals(id)){
                        row.setAlpha(0);row.setTranslationX(a.dp(23));row.setScaleX(.86f);row.setScaleY(.65f);
                        row.animate().alpha(1).translationX(0).scaleX(1).scaleY(1).setDuration(470)
                            .setInterpolator(MainActivity.spring).start();
                    }else if(row==newCard&&before.get(entry.getKey())!=oldCard){
                        a.enter(row,4);
                    }else if(prev!=null){
                        float delta=prev-top(row);
                        if(Math.abs(delta)<1)continue;
                        row.setTranslationY(Math.max(-a.dp(160),Math.min(a.dp(160),delta)));
                        row.animate().translationY(0).setStartDelay(leaving?75:0).setDuration(415)
                            .setInterpolator(MainActivity.spring).withEndAction(()->row.animate().setStartDelay(0)).start();
                    }else{
                        row.setAlpha(0);row.setTranslationY(a.dp(9));
                        row.animate().alpha(1).translationY(0).setStartDelay(leaving?95:0).setDuration(380)
                            .setInterpolator(MainActivity.spring).withEndAction(()->row.animate().setStartDelay(0)).start();
                    }
                }
                return true;
            }
        });
    }
}
