package app.isol.dump;

import android.animation.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.util.function.Consumer;
import java.time.format.DateTimeFormatter;

// One indicator under real, accessible day cells. Only the date and agenda change on a tap.
final class DayGrid extends ViewGroup {
    private final MainActivity a;
    private final boolean compact;
    private final Set<LocalDate> marked;
    private final Consumer<LocalDate> onPick;
    private final int head,row;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds=new RectF();
    private final DateTimeFormatter full=DateTimeFormatter.ofPattern("yyyy년 M월 d일 EEEE",Locale.KOREAN);
    private final TextView[] numbers=new TextView[32];
    private int offset,count,rows;
    private LocalDate value;
    private float cx,cy,stretch,opacity=1;
    private ValueAnimator travel;
    private Shader glass;
    DayGrid(MainActivity host,LocalDate day,boolean small,Set<LocalDate> markedDays,Consumer<LocalDate> listener){
        super(host);a=host;compact=small;marked=markedDays;onPick=listener;
        head=a.dp(small?26:28);row=a.dp(small?38:44);
        setWillNotDraw(false);
        month(day);
    }
    private int color(int n){
        if(value.withDayOfMonth(n).equals(a.today))return a.ACCENT;
        return (offset+n-1)%7==0?(a.dark?0xffffacb5:0xffb32948):a.INK;
    }
    private void month(LocalDate day){
        stop();
        value=day;
        removeAllViews();Arrays.fill(numbers,null);
        offset=day.withDayOfMonth(1).getDayOfWeek().getValue()%7;
        count=day.lengthOfMonth();rows=compact?6:(offset+count+6)/7;
        for(int c=0;c<7;c++){
            TextView v=a.text("일월화수목금토".substring(c,c+1),compact?12:13,a.MUTED,false);
            v.setGravity(Gravity.CENTER);addView(v);
        }
        for(int n=1;n<=count;n++){
            LocalDate d=value.withDayOfMonth(n);
            boolean active=d.equals(value);
            TextView v=numbers[n]=a.text(""+n,compact?15:16,active?MainActivity.WHITE:color(n),active||d.equals(a.today));
            v.setGravity(Gravity.CENTER);v.setSelected(active);
            v.setContentDescription(d.format(full)+(marked.contains(d)?", 기록 있음":""));
            v.setOnClickListener(view->select(d));
            addView(v);
        }
        requestLayout();
    }
    protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w);
        setMeasuredDimension(width,resolveSize(head+rows*row,h));
        for(int n=0;n<getChildCount();n++)getChildAt(n).measure(
            MeasureSpec.makeMeasureSpec(width/7,MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(n<7?head:row,MeasureSpec.EXACTLY));
    }
    protected void onLayout(boolean changed,int l,int t,int r,int b){
        int w=r-l;
        for(int n=0;n<getChildCount();n++){
            int index=n<7?n:offset+n-7;
            int col=index%7,y=n<7?0:head+row*(index/7);
            getChildAt(n).layout(col*w/7,y,(col+1)*w/7,y+(n<7?head:row));
        }
        if(changed||travel==null){
            stop();
            TextView selected=numbers[value.getDayOfMonth()];
            cx=x(selected);cy=y(selected);selected.setTextColor(MainActivity.WHITE);
            glass=new LinearGradient(0,-row*.48f,0,row*.48f,
                Palette.blend(a.FILL,MainActivity.WHITE,.065f),a.FILL,Shader.TileMode.CLAMP);
        }
    }
    private static float x(View v){return (v.getLeft()+v.getRight())*.5f;}
    private static float y(View v){return (v.getTop()+v.getBottom())*.5f;}
    private void stop(){
        if(travel!=null){travel.removeAllListeners();travel.cancel();travel=null;}
        stretch=0;opacity=1;
        if(value!=null)for(int n=1;n<=count;n++)
            if(numbers[n]!=null)numbers[n].setTextColor(n==value.getDayOfMonth()?MainActivity.WHITE:color(n));
    }
    protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
    void select(LocalDate target){
        if(target.equals(value))return;
        if(!YearMonth.from(value).equals(YearMonth.from(target))){
            int side=target.isAfter(value)?1:-1;
            month(target);onPick.accept(target);
            animate().cancel();setTranslationX(a.dp(10)*side);setAlpha(.7f);
            animate().translationX(0).alpha(1).setDuration(380).setInterpolator(MainActivity.spring).start();
            return;
        }
        stop();
        int old=value.getDayOfMonth(),next=target.getDayOfMonth();
        numbers[old].setSelected(false);
        numbers[old].setTextColor(color(old));
        numbers[old].setTypeface(value.equals(a.today)?a.labelFont:a.bodyFont);
        value=target;
        TextView cell=numbers[next];
        cell.setSelected(true);cell.setTypeface(a.labelFont);
        onPick.accept(value);
        float x0=cx,y0=cy,x1=x(cell),y1=y(cell);
        float distance=(float)Math.hypot(x1-x0,y1-y0);
        if(!ValueAnimator.areAnimatorsEnabled()||distance<1||getWidth()==0){
            cx=x1;cy=y1;cell.setTextColor(MainActivity.WHITE);invalidate();return;
        }
        // For larger jumps fade through the intervening days instead of sweeping over their text.
        boolean far=distance>row*1.85f;
        int idle=color(next);
        travel=ValueAnimator.ofFloat(0,1);
        travel.setDuration(far?460:405);
        travel.setInterpolator(new android.view.animation.LinearInterpolator());
        travel.addUpdateListener(anim->{
            float t=anim.getAnimatedFraction();
            float p=Impact.spring(t);
            float u=Math.min(1,p),arc=4*u*(1-u);
            float extra=Math.min(distance,row*.72f)*Math.max(0,p-1)/distance;
            float margin=Math.min(row*.465f,getWidth()/15f);
            cx=Math.max(margin,Math.min(getWidth()-margin,x0+(x1-x0)*(u+extra)));
            cy=Math.max(head+margin,Math.min(getHeight()-margin,y0+(y1-y0)*(u+extra)));
            stretch=(far?-.18f*arc:.045f*arc)+.19f*Impact.stretch(t);
            opacity=far?1-.88f*arc:1;
            boolean covered=opacity>.56f&&Math.hypot(cx-x1,cy-y1)<margin*.88f;
            cell.setTextColor(covered?MainActivity.WHITE:idle);
            boolean leaving=opacity>.56f&&Math.hypot(cx-x(numbers[old]),cy-y(numbers[old]))<margin*.88f;
            numbers[old].setTextColor(leaving?MainActivity.WHITE:color(old));
            invalidate();
        });
        travel.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator anim){travel=null;numbers[old].setTextColor(color(old));cell.setTextColor(MainActivity.WHITE);}
        });
        travel.start();
    }
    protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float radius=Math.min(row*.465f,getWidth()/15f);
        float corner=radius*.82f;
        float border=Math.max(1,a.dp(.7f))*.5f;
        float extent=radius+border;
        float sx=Math.min(1+stretch,Math.min(cx,getWidth()-cx)/extent);
        float sy=Math.min(1-Math.abs(stretch)*.55f,Math.min(cy-head,getHeight()-cy)/extent);
        canvas.save();canvas.translate(cx,cy);canvas.scale(Math.max(0,sx),Math.max(0,sy));
        bounds.set(-radius,-radius,radius,radius);
        paint.setStyle(Paint.Style.FILL);paint.setShader(glass);paint.setAlpha((int)(255*opacity));
        canvas.drawRoundRect(bounds,corner,corner,paint);
        paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,a.dp(.7f)));
        paint.setColor(0x4cffffff);paint.setAlpha((int)(76*opacity));
        canvas.drawRoundRect(bounds,corner,corner,paint);canvas.restore();
        paint.setStyle(Paint.Style.FILL);
        for(LocalDate d:marked){
            TextView v=numbers[d.getDayOfMonth()];
            if(v==null)continue;
            paint.setColor(d.equals(value)&&Math.abs(cx-x(v))<radius*.6f&&Math.abs(cy-y(v))<radius*.6f?MainActivity.WHITE:a.ACCENT);
            canvas.drawCircle(x(v),y(v)+Math.min(a.dp(14),radius*.76f),a.dp(2),paint);
        }
    }
}
