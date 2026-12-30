package app.isol.dump;

import android.animation.ValueAnimator;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static app.isol.dump.MainActivity.*;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

/** Both projections use the same items. Only expanded sections register selection targets. */
final class Inbox {
    private static final String PREF="inboxByCategory";
    final MainActivity a;
    final List<Item> items;
    final LinearLayout list,options;
    final View lens;
    final FrameLayout track;
    int trackIndex;
    final LinearLayout[] buttons=new LinearLayout[2];
    boolean category;

    Inbox(MainActivity host,List<Item> records){
        a=host;items=records;category=a.getPreferences(0).getBoolean(PREF,false);
        track=new FrameLayout(a);track.setBackground(a.lens(26,false));a.pad(track,5,5);
        lens=new View(a);
        lens.setBackground(a.selectedGlass(22));
        // The moving background must not determine the height of a wrap-content
        // toolbar. A MATCH_PARENT child measures to the full available screen.
        track.addView(lens,new FrameLayout.LayoutParams(1,1));
        options=new LensLabels(a);
        for(int i=0;i<2;i++){
            final boolean byCategory=i==1;
            LinearLayout button=buttons[i]=a.box(true);button.setGravity(Gravity.CENTER);
            button.setMinimumHeight(a.dp(44));
            a.tap(button,()->{
                if(category==byCategory)return;
                category=byCategory;
                a.getPreferences(0).edit().putBoolean(PREF,category).apply();
                draw(true);
            });
            options.addView(button,a.flex());
        }
        options.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l!=or-ol||b-t!=ob-ot)move(false);
        });
        track.addView(options,new FrameLayout.LayoutParams(MATCH,WRAP));
        a.body.addView(track,a.lp(MATCH,WRAP));
        list=a.box(false);a.body.addView(list,a.lp(MATCH,WRAP));
        draw(false);
    }
    void attach(LinearLayout panel){
        trackIndex=a.body.indexOfChild(track);
        a.body.removeView(track);track.setBackground(null);
        panel.addView(track,a.lp(MATCH,WRAP));
    }
    void detach(LinearLayout panel){
        panel.removeView(track);track.setBackground(a.lens(26,false));
        a.body.addView(track,trackIndex,a.lp(MATCH,WRAP));
    }
    private boolean busy(){
        if(!a.selection.active())return false;
        a.toast("선택을 끝낸 뒤 카테고리를 접거나 펼칠 수 있어요.");return true;
    }
    private void move(boolean animate){
        View target=buttons[category?1:0];
        if(target.getWidth()==0)return;
        ViewGroup.LayoutParams size=lens.getLayoutParams();
        if(size.width!=target.getWidth()||size.height!=options.getHeight()){
            size.width=target.getWidth();size.height=options.getHeight();lens.requestLayout();
        }
        if(animate)a.slideLens(lens,options,target.getLeft(),options.getWidth()-target.getWidth());
        else {
            if(lens.getTag() instanceof ValueAnimator)((ValueAnimator)lens.getTag()).cancel();
            lens.setTranslationX(target.getLeft());lens.setScaleX(1);lens.setScaleY(1);
            ((GlassSurface)lens.getBackground()).tilt(0);options.invalidate();
        }
    }
    private String date(LocalDate day){
        return day.format(DateTimeFormatter.ofPattern(day.getYear()==a.today.getYear()?"M월 d일":"yyyy년 M월 d일",Locale.KOREAN));
    }
    private String dateHeader(LocalDate day){
        String prefix=day.equals(a.today)?"오늘":day.equals(a.today.minusDays(1))?"어제":day.equals(a.today.plusDays(1))?"내일":"";
        return (prefix.isEmpty()?"":prefix+"  ·  ")+date(day);
    }
    private void draw(boolean slide){
        for(int i=0;i<2;i++){
            boolean on=i==(category?1:0);
            int color=a.MUTED;
            LinearLayout button=buttons[i];button.removeAllViews();button.setSelected(on);
            button.addView(new Art.Symbol(a,i==0?"캘린더":"분류",color),a.lp(a.dp(19),a.dp(19)));
            TextView label=a.text(i==0?"날짜별":"카테고리별",15,color,true);a.pad(label,6,3);
            button.addView(label);
        }
        move(slide);
        // Rebind cells by stable record ID without leaving selection mode.
        a.selection.cells.clear();list.removeAllViews();
        if(items.isEmpty())a.empty(list,"빠른 기록에 떠오른 생각을 남겨보세요.");
        Map<String,List<Item>> groups=new LinkedHashMap<>();
        for(Item item:items){
            String key=category?item.category():item.day.toString();
            groups.computeIfAbsent(key,k->new ArrayList<>()).add(item);
        }
        a.foldedCategories.retainAll(categories());
        if(category&&a.selection.active()){
            for(Item item:items)if(a.selection.checked.contains(item.id))a.foldedCategories.remove(item.category());
        }
        for(Map.Entry<String,List<Item>> group:groups.entrySet()){
            String key=group.getKey();List<Item> rows=group.getValue();
            boolean folded=category&&a.foldedCategories.contains(key);
            a.gap(list,category?9:15);
            LinearLayout head=a.box(true);a.pad(head,5,4);
            head.setMinimumHeight(a.dp(category?44:36));
            head.setTag("inbox:"+key);
            String symbol=category?(rows.get(0).type==COST?"wallet":rows.get(0).type==EVENT?"캘린더":key):"캘린더";
            head.addView(new Art.Symbol(a,symbol,a.ACCENT),a.lp(a.dp(17),a.dp(17)));
            head.addView(new Space(a),a.lp(a.dp(7),1));
            head.addView(a.text(category?key:dateHeader(rows.get(0).day),16,category?a.INK:a.MUTED,true),a.flex());
            if(category){
                long total=0;for(Item row:rows)total+=row.cost;
                TextView info=a.text(rows.get(0).type==COST?won(total):rows.size()+"개",14,a.MUTED,true);
                info.setMaxWidth(a.dp(165));a.pad(info,5,1);head.addView(info);
                View arrow=new Art.Symbol(a,folded?"다음":"펼침",a.MUTED);
                arrow.setContentDescription(folded?"펼치기":"접기");head.addView(arrow,a.lp(a.dp(17),a.dp(17)));
                a.tap(head,()->{
                    if(busy())return;
                    if(folded)a.foldedCategories.remove(key);else a.foldedCategories.add(key);
                    draw(false);
                });
            }
            list.addView(head,a.lp(MATCH,WRAP));
            if(folded)continue;
            a.gap(list,4);
            LinearLayout card=a.group(list);
            for(Item item:rows){
                String secondary=category?date(item.day):item.category();
                a.row(card,item,true,null,secondary);
            }
        }
        if(a.selection.active())a.selection.rebind();
        if(slide){
            a.scroll.scrollTo(0,0);
            if(ValueAnimator.areAnimatorsEnabled()){
                list.animate().cancel();list.setAlpha(.50f);list.setTranslationX(a.dp(category?22:-22));
                list.animate().alpha(1).translationX(0).setDuration(250).setInterpolator(ease).start();
            }
        }
    }
    private Set<String> categories(){
        Set<String> keys=new HashSet<>();
        for(Item item:items)keys.add(item.category());
        return keys;
    }
}
