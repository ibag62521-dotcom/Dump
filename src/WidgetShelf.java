package app.isol.dump;
import android.appwidget.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import static app.isol.dump.MainActivity.*;

final class WidgetShelf {
    final MainActivity a;
    final int width;
    WidgetShelf(MainActivity a){
        this.a=a;
        width=Math.max(214,(int)(Math.min(a.dp(620),a.root.getWidth()-a.dp(16))/a.getResources().getDisplayMetrics().density)-34);
        LinearLayout l=a.box(false),bar=a.box(true);bar.addView(a.text("홈 화면 위젯",23,a.INK,true),a.flex());l.addView(bar,a.lp(MATCH,WRAP));
        MotionSheet dialog=a.sheet(l);
        bar.addView(a.icon("닫기",a.MUTED,24,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        l.addView(a.text("원하는 위젯을 눌러 홈 화면에 추가하세요.",14,a.MUTED,false),a.lp(MATCH,WRAP));
        a.gap(l,18);
        pair(l,0,2,64);a.gap(l,14);single(l,1,58);a.gap(l,14);pair(l,3,4,122);a.gap(l,14);single(l,5,126);a.gap(l,14);single(l,6,284);
    }
    void single(LinearLayout l,int k,int h){l.addView(sample(k,width,h),a.lp(MATCH,WRAP));}
    void pair(LinearLayout l,int i,int j,int h){
        LinearLayout row=a.box(true);int w=(width-12)/2;
        row.addView(sample(i,w,h),a.flex());row.addView(new Space(a),a.lp(a.dp(12),1));row.addView(sample(j,w,h),a.flex());l.addView(row,a.lp(MATCH,WRAP));
    }
    View sample(int k,int w,int h){
        LinearLayout group=a.box(false);
        FrameLayout frame=new FrameLayout(a);
        if(k==0)w=h;
        View v=new Widgets.Tile(a,a.db,k,w,h).r.apply(a,frame);
        // The gallery has no launcher to provide a shape.
        v.setClipToOutline(true);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        frame.addView(v,new FrameLayout.LayoutParams(MATCH,MATCH));
        View touch=new View(a);
        touch.setContentDescription(Widgets.names[k]+" 위젯 추가");
        a.tap(touch,()->{
            AppWidgetManager m=AppWidgetManager.getInstance(a);
            if(!m.isRequestPinAppWidgetSupported()||!m.requestPinAppWidget(new ComponentName(a,Widgets.types[k]),null,null))
                a.toast("홈 화면을 길게 눌러 위젯에서 Dump를 선택하세요.");
        });
        frame.addView(touch,new FrameLayout.LayoutParams(MATCH,MATCH));
        group.addView(frame,a.lp(k==0?a.dp(w):MATCH,a.dp(h)));
        a.gap(group,5);TextView label=a.text(Widgets.names[k]+"  ·  "+Widgets.cols[k]+"×"+Widgets.rows[k]+(k==6?" · 크기 조절":""),13,a.MUTED,true);
        label.setGravity(Gravity.CENTER);group.addView(label,a.lp(MATCH,WRAP));
        return group;
    }
}
