package app.isol.dump;

import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;
import static app.isol.dump.MainActivity.*;

final class ExpensePicker {
    static final class Button extends FrameLayout {
        final MainActivity host;
        String shown;
        Button(MainActivity a){super(a);host=a;}
        void bind(String title,long cost,String key,Consumer<String> save){
            ExpenseIcons icon=ExpenseIcons.resolve(title,key);
            setContentDescription("지출 아이콘 변경 · "+icon.label);
            if(!icon.key.equals(shown)){
                shown=icon.key;removeAllViews();
                View glyph=new Art.Symbol(host,shown,host.ACCENT);
                addView(glyph,new LayoutParams(host.dp(23),host.dp(23),Gravity.CENTER));
                View arrow=new Art.Symbol(host,"펼침",host.MUTED);
                LayoutParams hint=new LayoutParams(host.dp(11),host.dp(11),Gravity.END|Gravity.CENTER_VERTICAL);
                addView(arrow,hint);
                if(isLaidOut()&&ValueAnimator.areAnimatorsEnabled())host.enter(glyph,3);
            }
            host.tap(this,()->new ExpensePicker(host,title,cost,key,next->{
                save.accept(next);bind(title,cost,next,save);
            }));
        }
    }

    private final MainActivity a;
    private final String title;
    private final FrameLayout preview;
    private final TextView auto,manual;
    private final Map<ExpenseIcons,FrameLayout> tiles=new LinkedHashMap<>();
    private String choice;
    private boolean automatic;

    ExpensePicker(MainActivity host,String name,long price,String key,Consumer<String> save){
        a=host;title=name;choice=ExpenseIcons.resolve(name,key).key;
        automatic=!ExpenseIcons.ALL.containsKey(key);
        LinearLayout list=a.box(false),header=a.box(false),top=a.box(true);
        MotionSheet dialog=new MotionSheet(a,list,false,true);
        top.addView(a.text("지출 아이콘",23,a.INK,true),a.flex());
        top.addView(a.icon("닫기",a.MUTED,23,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        header.addView(top,a.lp(MATCH,WRAP));a.gap(header,9);
        LinearLayout example=a.box(true);example.setBackground(a.surface(18));a.pad(example,12,10);
        preview=new FrameLayout(a);preview.setBackground(a.round(a.PALE,14));
        example.addView(preview,a.lp(a.dp(46),a.dp(46)));
        LinearLayout labels=a.box(false);a.pad(labels,12,0);
        TextView text=a.text(title.isEmpty()?"지출":title,17,a.INK,true);
        text.setSingleLine(true);text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(text,a.lp(MATCH,WRAP));a.gap(labels,4);
        labels.addView(a.text(Parser.won(price),14,a.MUTED,false),a.lp(MATCH,WRAP));
        example.addView(labels,a.flex());header.addView(example,a.lp(MATCH,WRAP));a.gap(header,12);
        LinearLayout track=a.box(true);track.setBackground(a.track());a.pad(track,3,3);
        auto=a.action("자동 추천",a.MUTED,()->{automatic=true;paint();});
        manual=a.action("직접 선택",a.MUTED,()->{automatic=false;paint();});
        for(TextView tab:new TextView[]{auto,manual}){
            a.pad(tab,2,6);tab.setMinHeight(a.dp(41));track.addView(tab,a.flex());
        }
        header.addView(track,a.lp(MATCH,WRAP));
        String group="";LinearLayout row=null;int col=0;
        for(ExpenseIcons icon:ExpenseIcons.ALL.values()){
            if(!icon.group.equals(group)){
                group=icon.group;col=0;
                a.gap(list,13);list.addView(a.text(group,15,a.MUTED,true),a.lp(MATCH,WRAP));
            }
            if(col++%5==0){row=a.box(true);a.gap(list,6);list.addView(row,a.lp(MATCH,WRAP));}
            FrameLayout tile=new FrameLayout(a);tiles.put(icon,tile);
            tile.setContentDescription(icon.label);
            tile.addView(new Art.Symbol(a,icon.key,a.ACCENT),new FrameLayout.LayoutParams(a.dp(27),a.dp(27),Gravity.CENTER));
            View mark=new Art.Symbol(a,"완료",WHITE);mark.setBackground(a.round(a.FILL,10));
            FrameLayout.LayoutParams spot=new FrameLayout.LayoutParams(a.dp(15),a.dp(15),Gravity.TOP|Gravity.END);
            spot.setMargins(0,a.dp(3),a.dp(3),0);tile.addView(mark,spot);
            a.tap(tile,()->{choice=icon.key;automatic=false;paint();});
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(54),1);
            p.setMargins(a.dp(3),0,a.dp(3),0);row.addView(tile,p);
        }
        TextView apply=a.action("적용",WHITE,()->{save.accept(automatic?"":choice);dialog.dismiss();});
        apply.setBackground(a.round(a.FILL,26));
        // On a small or landscape display let the header scroll with the options.
        if(a.getResources().getConfiguration().screenHeightDp>=540)dialog.pin(header);
        else list.addView(header,0,a.lp(MATCH,WRAP));
        dialog.footer(apply);
        paint();dialog.show();
    }
    void paint(){
        ExpenseIcons icon=ExpenseIcons.resolve(title,automatic?"":choice);
        preview.removeAllViews();preview.setContentDescription(icon.label+" 미리보기");
        View glyph=new Art.Symbol(a,icon.key,a.ACCENT);
        preview.addView(glyph,new FrameLayout.LayoutParams(a.dp(28),a.dp(28),Gravity.CENTER));
        if(preview.isLaidOut()&&ValueAnimator.areAnimatorsEnabled())a.enter(glyph,4);
        for(TextView t:new TextView[]{auto,manual}){
            boolean on=(t==auto)==automatic;
            t.setSelected(on);t.setTextColor(on?WHITE:a.MUTED);t.setBackground(on?a.round(a.FILL,22):null);
        }
        for(Map.Entry<ExpenseIcons,FrameLayout> e:tiles.entrySet()){
            FrameLayout tile=e.getValue();boolean on=e.getKey()==icon;
            tile.setSelected(on);tile.getChildAt(1).setVisibility(on?View.VISIBLE:View.INVISIBLE);
            GradientDrawable bg=a.round(on?a.PALE:a.FIELD,15);
            if(on)bg.setStroke(a.dp(1),a.ACCENT);
            tile.setBackground(bg);
        }
    }
}
