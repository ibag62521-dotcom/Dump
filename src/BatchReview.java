package app.isol.dump;

import android.app.Dialog;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import static app.isol.dump.MainActivity.*;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

final class BatchReview {
    final MainActivity a;
    final Dialog parent,dialog;
    final LinearLayout content;
    final ArrayList<Entry> entries=new ArrayList<>();
    boolean saved;

    BatchReview(MainActivity a,Dialog parent,List<Batch.Part> parts,String rule){
        this.a=a;this.parent=parent;
        content=a.box(false);
        LinearLayout bar=a.box(true);
        bar.addView(a.text("기록 확인",23,a.INK,true),a.flex());
        content.addView(bar,a.lp(MATCH,WRAP));a.gap(content,10);
        dialog=a.sheet(content);
        View previous=parent.getWindow().getDecorView();
        previous.setAlpha(0);
        dialog.setOnDismissListener(d->{if(!saved&&parent.isShowing())a.returnToSheet(previous);});
        bar.addView(a.icon("닫기",a.MUTED,23,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        for(Batch.Part p:parts)entries.add(new Entry(p,rule));
        a.gap(content,4);
        TextView save=a.action("기록 "+entries.size()+"개 저장",WHITE,this::save);
        save.setBackground(a.tintedGlass(a.FILL,26));content.addView(save,a.lp(MATCH,a.dp(52)));
    }
    final class Entry {
        final Item item=new Item();
        final EditText name;
        EditText price;
        boolean ambiguous;
        final TextView[] periods=new TextView[2];
        TextView clock,alarm;
        Entry(Batch.Part p,String rule){
            item.type=p.type;item.time=p.time;item.day=p.date;ambiguous=p.ambiguous;
            boolean timed=!item.time.isEmpty()&&(item.type==EVENT||item.type==TASK);
            item.rule=timed?rule:"";
            LinearLayout card=a.box(false),header=a.box(true);
            card.setBackground(a.surface(22));a.pad(card,14,8);
            TextView badge=a.text(labels[p.type],14,a.ACCENT,true);a.pad(badge,11,5);badge.setBackground(a.tintedGlass(a.PALE,16));
            header.addView(badge);header.addView(new Space(a),a.flex());
            TextView day=a.action(dayLabel(),a.MUTED,()->{});
            day.setTextSize(14);a.pad(day,5,5);
            a.tap(day,()->GlassPrompt.date(a,item.day,d->{item.day=d;day.setText(dayLabel());}));
            header.addView(day);card.addView(header,a.lp(MATCH,WRAP));
            name=a.field("제목",p.title);name.setSingleLine(true);name.setTextSize(UiStyle.size(19));
            name.setTypeface(a.labelFont);name.setBackground(null);a.pad(name,5,7);name.setMinHeight(a.dp(44));
            card.addView(name,a.lp(MATCH,WRAP));
            if(p.type==COST){
                a.line(card);
                LinearLayout line=a.box(true);
                line.addView(a.text("금액",15,a.MUTED,true));
                price=a.field("금액",String.format(Locale.KOREA,"%,d",p.cost));
                price.setInputType(InputType.TYPE_CLASS_NUMBER);price.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
                price.setTextColor(a.ACCENT);price.setBackground(null);a.pad(price,6,10);price.setMinHeight(a.dp(48));
                price.setOnFocusChangeListener((v,active)->{
                    String raw=price.getText().toString().replace(",","");
                    if(active){price.setText(raw);price.setSelection(raw.length());}
                    else if(amount(raw)>0)price.setText(String.format(Locale.KOREA,"%,d",amount(raw)));
                });
                ExpensePicker.Button icon=new ExpensePicker.Button(a);
                Runnable updateIcon=()->icon.bind(name.getText().toString(),amount(price.getText().toString().replace(",","")),item.iconKey,
                    value->item.iconKey=value);
                a.watch(name,updateIcon);a.watch(price,updateIcon);updateIcon.run();
                line.addView(icon,0,a.lp(a.dp(48),a.dp(48)));
                line.addView(price,a.flex());line.addView(a.text("원",15,a.MUTED,true));a.pad(line,5,0);
                card.addView(line,a.lp(MATCH,WRAP));
            }else if(timed){
                a.line(card);a.gap(card,6);
                LinearLayout line=a.box(true);
                clock=a.action(p.displayTime(),a.ACCENT,()->GlassPrompt.time(a,LocalTime.parse(item.time),this::setTime));
                clock.setGravity(Gravity.CENTER_VERTICAL);a.pad(clock,5,6);
                line.addView(clock,a.flex());
                LinearLayout track=a.box(true);a.pad(track,3,3);track.setBackground(a.track());
                for(int half=0;half<2;half++){
                    int h=half;
                    periods[h]=a.action(h==0?"오전":"오후",a.MUTED,()->{
                        LocalTime t=LocalTime.parse(item.time);
                        setTime(t.withHour(t.getHour()%12+h*12));a.enter(periods[h],2);
                    });
                    a.pad(periods[h],4,4);periods[h].setMinHeight(a.dp(40));periods[h].setTextSize(15);
                    track.addView(periods[h],a.lp(a.dp(62),WRAP));
                }
                line.addView(track);card.addView(line,a.lp(MATCH,WRAP));
                LinearLayout settings=a.box(true);a.pad(settings,5,3);settings.setMinimumHeight(a.dp(46));
                settings.addView(new Art.Symbol(a,"알림 설정",a.ACCENT),a.lp(a.dp(18),a.dp(18)));
                alarm=a.text("",14,a.MUTED,true);a.pad(alarm,7,1);
                settings.addView(alarm,a.flex());settings.addView(new Art.Symbol(a,"다음",a.MUTED),a.lp(a.dp(16),a.dp(16)));
                a.tap(settings,()->a.alertSheet=new AlertSheet(a,dialog,item.rule,s->{item.rule=s;sync();}));
                card.addView(settings,a.lp(MATCH,WRAP));sync();
            }
            content.addView(card,a.lp(MATCH,WRAP));a.gap(content,12);
        }
        String dayLabel(){return item.day.getYear()==a.today.getYear()?item.day.format(a.dateFmt):item.day.toString();}
        void setTime(LocalTime time){item.time=time.toString();ambiguous=false;sync();}
        void sync(){
            int half=LocalTime.parse(item.time).getHour()/12;
            if(!ambiguous)clock.setText(item.time);
            for(int i=0;i<2;i++){
                boolean on=!ambiguous&&i==half;
                periods[i].setSelected(on);periods[i].setTextColor(on?a.ACCENT:a.MUTED);
                periods[i].setBackground(on?a.selectedGlass(22):null);
            }
            alarm.setText("알림  ·  "+Alerts.rule(a,item.rule).summary());
        }
        boolean validate(){
            item.title=name.getText().toString().trim();
            if(item.title.isEmpty()){name.setError("제목을 입력해 주세요.");name.requestFocus();return false;}
            if(price!=null){
                item.cost=amount(price.getText().toString().replace(",",""));
                if(item.cost==0){price.setError("금액을 확인해 주세요.");price.requestFocus();return false;}
            }
            if(ambiguous){
                clock.requestRectangleOnScreen(new android.graphics.Rect(0,0,clock.getWidth(),clock.getHeight()));
                a.toast(item.title+"의 오전 또는 오후를 골라주세요.");a.enter(clock,4);return false;
            }
            return true;
        }
    }
    private void save(){
        if(saved)return;
        Item[] items=new Item[entries.size()];
        for(int i=0;i<entries.size();i++){
            Entry e=entries.get(i);
            if(!e.validate())return;
            items[i]=e.item;
        }
        try{a.db.saveAll(items);}
        catch(android.database.sqlite.SQLiteException ex){a.toast("기록을 저장하지 못했어요. 저장 공간을 확인해 주세요.");return;}
        saved=true;a.finishDraft();if(a.tab==3)a.selected=items[0].day;
        dialog.dismiss();parent.dismiss();a.render(true);
        a.toast("기록 "+items.length+"개를 저장했어요.");
        for(Item i:items)if(i.fire>0){a.afterSave(i);break;}
    }
}
