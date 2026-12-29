package app.isol.dump;

import android.graphics.*;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;
import android.view.*;
import android.widget.*;
import static app.isol.dump.MainActivity.*;

/** The sparkle is a display span, never part of the stored or searchable note. */
final class NoteStyle {
    private NoteStyle(){}
    static void apply(MainActivity a,TextView view,String text){
        int tint=a.colors.key.equals("graphite")?(a.dark?0xffadd0ff:0xff315fa1):a.ACCENT;
        view.setTextColor(tint);view.setTypeface(a.labelFont);
        SpannableString copy=new SpannableString(text+"\u2060✧");
        copy.setSpan(new ReplacementSpan(){
            public int getSize(Paint paint,CharSequence s,int start,int end,Paint.FontMetricsInt metrics){
                if(metrics!=null)paint.getFontMetricsInt(metrics);
                return Math.round(1.2f*paint.getTextSize());
            }
            public void draw(Canvas canvas,CharSequence s,int start,int end,float x,int top,int y,int bottom,Paint paint){
                Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
                pen.setColor(tint);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.9f);pen.setStrokeJoin(Paint.Join.ROUND);
                float size=paint.getTextSize();
                canvas.save();canvas.translate(x+.16f*size,y+(paint.ascent()+paint.descent()-size)*.5f);
                canvas.scale(size/24,size/24);canvas.drawPath(Art.parse(Art.paths.get("자동 정리")),pen);
                canvas.restore();
            }
        },copy.length()-1,copy.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(copy);
    }
    static View button(MainActivity a,boolean on,Runnable click){
        FrameLayout target=new FrameLayout(a);
        target.setSelected(on);
        LinearLayout chip=a.box(true);
        int fg=on?WHITE:a.ACCENT;
        chip.setBackground(a.round(on?a.FILL:Palette.alpha(a.ACCENT,a.dark?39:20),24));
        a.pad(chip,12,7);chip.setMinimumHeight(a.dp(37));
        chip.addView(new Art.Symbol(a,"자동 정리",fg),a.lp(a.dp(19),a.dp(19)));
        chip.addView(new Space(a),a.lp(a.dp(5),1));
        chip.addView(a.text("자동 정리",14,fg,true));
        target.addView(chip,new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.CENTER));
        target.setMinimumHeight(a.dp(48));target.setTooltipText(on?"원문으로 돌아가기":"메모 자동 정리");
        a.tap(target,click);return target;
    }
}
