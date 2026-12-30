package app.isol.dump;

import android.animation.ValueAnimator;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import static app.isol.dump.Parser.*;

// Both fields share one measured space, independent of the category indicator.
final class EditorDetails extends FrameLayout {
    private final View alarm, amount;
    final ExpensePicker.Button icon;
    private final EditText price, title;
    private View current;
    private boolean bound;
    private float expansion;
    private ValueAnimator change;

    EditorDetails(MainActivity host,View alarm,EditText price,EditText title){
        super(host);
        this.alarm=alarm;this.price=price;this.title=title;
        setBackground(host.tintedGlass(host.FIELD,17));
        price.setBackground(null);
        LinearLayout row=host.box(true);
        amount=row;
        price.setContentDescription("금액 (원)");
        icon=new ExpensePicker.Button(host);
        row.addView(icon,host.lp(host.dp(50),host.dp(48)));
        row.addView(price,host.flex());
        TextView unit=host.text("원",16,host.MUTED,true);
        host.pad(unit,15,0);row.addView(unit);
        // Keep both measured, including when one is invisible.
        for(View field:new View[]{alarm,amount}){
            field.setMinimumHeight(host.dp(48));
            field.setVisibility(INVISIBLE);
            field.setAlpha(0);
            addView(field,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT,Gravity.CENTER_VERTICAL));
        }
    }
    protected void onMeasure(int w,int h){
        super.onMeasure(w,h);
        setMeasuredDimension(getMeasuredWidth(),Math.round(getMeasuredHeight()*expansion));
    }
    void select(int type){
        View next=type==COST?amount:(type==EVENT||type==TASK?alarm:null);
        if(bound&&next==current)return;
        if(change!=null)change.cancel();
        if(price.hasFocus()&&next!=amount)title.requestFocus();
        current=next;
        boolean animate=bound&&isLaidOut()&&ValueAnimator.areAnimatorsEnabled();
        bound=true;
        if(!animate){finish();return;}
        final float start=expansion,end=next==null?0:1;
        final float fromAlarm=alarm.getAlpha(),fromPrice=amount.getAlpha();
        if(next!=null)next.setVisibility(VISIBLE);
        alarm.setEnabled(next==alarm);
        price.setEnabled(next==amount);
        change=ValueAnimator.ofFloat(0,1);
        change.setDuration(start==end?135:175);
        change.setInterpolator(new LinearInterpolator());
        change.addUpdateListener(v->{
            float t=v.getAnimatedFraction();
            if(t>=1){finish();return;}
            if(start!=end){
                expansion=start+(end-start)*Impact.smooth(t);
                setAlpha(expansion);requestLayout();
            }
            // Fade out first so the two labels never compete for contrast.
            float out=1-Impact.smooth(t/.5f);
            float in=Impact.smooth((t-.4f)/.6f);
            alarm.setAlpha(next==alarm?fromAlarm+(1-fromAlarm)*in:fromAlarm*out);
            amount.setAlpha(next==amount?fromPrice+(1-fromPrice)*in:fromPrice*out);
        });
        change.start();
    }
    private void finish(){
        price.setEnabled(current==amount);
        expansion=current==null?0:1;
        setAlpha(expansion);
        for(View field:new View[]{alarm,amount}){
            boolean active=field==current;
            field.setVisibility(active?VISIBLE:INVISIBLE);
            field.setAlpha(active?1:0);
            field.setEnabled(active);
        }
        requestLayout();
    }
    protected void onDetachedFromWindow(){
        if(change!=null){change.cancel();finish();}
        super.onDetachedFromWindow();
    }
}
