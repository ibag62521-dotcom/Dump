package app.isol.dump;

import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static app.isol.dump.MainActivity.*;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

/** A read-only spending overview, including records moved to the archive. */
final class SpendSheet {
    final MainActivity a;
    final MotionSheet dialog;
    final LinearLayout content,results;
    final TextView[] filters=new TextView[4];
    static final String[] PERIODS={"오늘","이번 주","이번 달","전체"};
    int period=SpendSummary.MONTH;

    SpendSheet(MainActivity a){
        this.a=a;
        content=a.box(false);
        LinearLayout top=a.box(true);
        top.addView(a.text("지출 모아보기",23,a.INK,true),a.flex());
        content.addView(top,a.lp(MATCH,WRAP));a.gap(content,12);
        LinearLayout track=a.box(true);a.pad(track,3,3);track.setBackground(a.track());
        for(int i=0;i<4;i++){
            final int index=i;
            TextView filter=filters[i]=a.action(PERIODS[i],a.MUTED,()->{period=index;render();});
            filter.setTextSize(14);a.pad(filter,1,6);filter.setMinHeight(a.dp(40));
            filter.setSingleLine(true);
            track.addView(filter,new LinearLayout.LayoutParams(0,a.dp(42),1));
        }
        content.addView(track,a.lp(MATCH,WRAP));a.gap(content,14);
        results=a.box(false);content.addView(results,a.lp(MATCH,WRAP));
        a.gap(content,16);
        dialog=a.sheet(content);
        top.addView(a.icon("닫기",a.MUTED,23,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        TextView close=a.action("닫기",a.ACCENT,dialog::dismiss);close.setBackground(a.tintedGlass(a.PALE,26));
        content.addView(close,a.lp(MATCH,a.dp(52)));
        render();
    }

    private void render(){
        for(int i=0;i<filters.length;i++){
            boolean active=period==i;
            filters[i].setSelected(active);
            filters[i].setTextColor(active?a.ACCENT:a.MUTED);
            filters[i].setBackground(active?a.selectedGlass(22):null);
        }
        LocalDate now=LocalDate.now();
        List<Item> expenses=a.db.read("type=?","day DESC,id DESC",Integer.toString(COST));
        SpendSummary<Item> summary=SpendSummary.of(expenses,period,now,i->i.day,i->i.cost);
        results.removeAllViews();
        LinearLayout total=a.box(false);total.setGravity(Gravity.START);a.pad(total,18,13);
        total.setBackground(a.tintedGlass(a.FIELD,23));
        total.addView(a.text(PERIODS[period]+" 지출 합계",15,a.MUTED,true),a.lp(MATCH,WRAP));a.gap(total,8);
        TextView amount=a.text(won(summary.total),33,a.ACCENT,true);
        amount.setSingleLine(true);amount.setAutoSizeTextTypeUniformWithConfiguration(17,33,1,TypedValue.COMPLEX_UNIT_SP);
        total.addView(amount,a.lp(MATCH,a.dp(45)));
        TextView count=a.text("지출 "+summary.count+"건",14,a.MUTED,false);
        count.setGravity(Gravity.END);total.addView(count,a.lp(MATCH,WRAP));
        results.addView(total,a.lp(MATCH,WRAP));
        if(summary.count==0){a.gap(results,12);a.empty(results,"해당 기간의 지출 기록이 없어요.");return;}
        for(Map.Entry<LocalDate,SpendSummary.Day<Item>> entry:summary.days.entrySet()){
            a.gap(results,18);
            LocalDate day=entry.getKey();SpendSummary.Day<Item> group=entry.getValue();
            LinearLayout head=a.box(true);a.pad(head,3,0);
            String label=day.format(DateTimeFormatter.ofPattern(day.getYear()==now.getYear()?"M월 d일":"yyyy년 M월 d일",Locale.KOREAN));
            head.addView(a.text(label,16,a.INK,true),a.flex());
            TextView subtotal=a.text(won(group.total),15,a.ACCENT,true);subtotal.setGravity(Gravity.END);head.addView(subtotal);
            results.addView(head,a.lp(MATCH,WRAP));a.gap(results,7);
            LinearLayout card=a.box(false);card.setBackground(a.surface(21));a.pad(card,9,0);
            for(int n=0;n<group.items.size();n++){
                Item item=group.items.get(n);
                if(n>0)((LinearLayout.LayoutParams)a.line(card).getLayoutParams()).leftMargin=a.dp(48);
                LinearLayout row=a.box(true);row.setMinimumHeight(a.dp(55));a.pad(row,5,7);
                FrameLayout badge=new FrameLayout(a);badge.setBackground(a.tintedGlass(a.PALE,12));
                badge.setContentDescription(item.icon().label+" 아이콘");
                badge.addView(new Art.Symbol(a,item.icon().key,a.ACCENT),new FrameLayout.LayoutParams(a.dp(20),a.dp(20),Gravity.CENTER));
                row.addView(badge,a.lp(a.dp(34),a.dp(34)));
                LinearLayout title=a.box(false);title.setGravity(Gravity.START);a.pad(title,9,0);
                TextView name=a.text(item.displayTitle(),16,a.INK,true);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
                title.addView(name,a.lp(MATCH,WRAP));
                if(item.saved){a.gap(title,3);title.addView(a.text("보관됨",12,a.MUTED,false),a.lp(MATCH,WRAP));}
                row.addView(title,a.flex());
                TextView price=a.text(won(item.cost),15,a.ACCENT,true);price.setGravity(Gravity.END);price.setMaxWidth(a.dp(155));
                row.addView(price,a.lp(WRAP,WRAP));
                card.addView(row,a.lp(MATCH,WRAP));
            }
            results.addView(card,a.lp(MATCH,WRAP));
        }
    }
}
