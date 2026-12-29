package app.isol.dump;

import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.*;
import android.text.InputFilter;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.time.*;
import java.util.Locale;
import java.util.function.*;
import static app.isol.dump.MainActivity.*;

// Small choices appear in place over their owner, without another bottom-sheet transition.
final class GlassPrompt {
    final MainActivity a;
    final MotionSheet dialog;
    final LinearLayout stack;
    final boolean danger;
    GlassPrompt(MainActivity host,String symbol,String title,boolean destructive){
        this(host,symbol,title,destructive,false);
    }
    GlassPrompt(MainActivity host,String symbol,String title,boolean destructive,boolean wheelSheet){
        a=host;danger=destructive;
        stack=a.box(false);
        dialog=new MotionSheet(a,stack,!wheelSheet,wheelSheet);
        dialog.setTitle(title);
        if(wheelSheet){
            TextView caption=a.text(title,22,a.INK,true);caption.setGravity(Gravity.CENTER);
            stack.addView(caption,a.lp(MATCH,a.dp(44)));a.gap(stack,14);return;
        }
        LinearLayout heading=a.box(true);
        FrameLayout badge=new FrameLayout(a);
        int tint=danger?(a.dark?0xffff96a0:0xffc3233c):a.ACCENT;
        badge.setBackground(a.round(danger?(a.dark?0x50ce4059:0x20ef405a):a.PALE,15));
        badge.addView(new Art.Symbol(a,symbol,tint),new FrameLayout.LayoutParams(a.dp(23),a.dp(23),Gravity.CENTER));
        heading.addView(badge,a.lp(a.dp(40),a.dp(40)));
        TextView caption=a.text(title,20,a.INK,true);a.pad(caption,10,2);
        heading.addView(caption,a.flex());
        if(symbol.equals("알림 설정"))heading.addView(a.icon("닫기",a.MUTED,21,dialog::dismiss),a.lp(a.dp(42),a.dp(44)));
        stack.addView(heading,a.lp(MATCH,WRAP));a.gap(stack,17);
    }
    void buttons(String label,Runnable accept){
        a.gap(stack,18);
        LinearLayout row=a.box(true);
        TextView no=a.action("취소",a.INK,dialog::dismiss);
        no.setBackground(a.round(a.FIELD,25));row.addView(no,a.flex());
        row.addView(new Space(a),a.lp(a.dp(10),1));
        TextView yes=a.action(label,WHITE,accept);
        yes.setBackground(a.round(danger?0xffce314a:a.FILL,25));row.addView(yes,a.flex());
        stack.addView(row,a.lp(MATCH,WRAP));
    }
    static void delete(MainActivity a,Records.Item item,Runnable confirm){
        GlassPrompt p=new GlassPrompt(a,"삭제","기록을 삭제할까요?",true);
        LinearLayout target=a.box(false);
        target.setBackground(a.round(a.FIELD,18));a.pad(target,15,13);
        TextView title=a.text(item.displayTitle(),17,a.INK,true);
        title.setMaxLines(3);title.setEllipsize(TextUtils.TruncateAt.END);
        target.addView(title,a.lp(MATCH,WRAP));a.gap(target,5);
        target.addView(a.text(item.subtitle(),14,a.MUTED,false),a.lp(MATCH,WRAP));
        p.stack.addView(target,a.lp(MATCH,WRAP));
        p.buttons("삭제",()->{p.dialog.dismiss();confirm.run();});
        p.dialog.show();
    }
    // All time and interval choices use the same optical-centred bottom sheet.
    void wheelRow(WheelPicker... columns){
        LinearLayout base=a.box(false);
        base.setBackground(a.round(a.dark?a.colors.tint(0xa823171c):a.colors.tint(0x72f3dbdf),24));
        a.pad(base,10,12);
        LinearLayout labels=a.box(true);
        for(WheelPicker wheel:columns){
            TextView t=a.text(wheel.label,14,a.MUTED,true);t.setGravity(Gravity.CENTER);
            labels.addView(t,new LinearLayout.LayoutParams(0,a.dp(39),1));
        }
        base.addView(labels,a.lp(MATCH,WRAP));
        FrameLayout track=new FrameLayout(a);
        View band=new View(a);band.setBackground(a.round(a.PALE,13));
        track.addView(band,new FrameLayout.LayoutParams(MATCH,a.dp(48),Gravity.CENTER));
        LinearLayout row=a.box(true);
        for(WheelPicker wheel:columns)row.addView(wheel,new LinearLayout.LayoutParams(0,MATCH,1));
        track.addView(row,new FrameLayout.LayoutParams(MATCH,MATCH));
        base.addView(track,a.lp(MATCH,a.dp(207)));
        a.gap(base,9);stack.addView(base,a.lp(MATCH,WRAP));
    }
    EditText direct(String initial,boolean clock){
        a.gap(stack,17);
        LinearLayout row=a.box(true);row.setBackground(a.round(a.FIELD,17));a.pad(row,13,4);
        TextView title=a.text("직접 입력",16,a.INK,true);row.addView(title,a.flex());
        LinearLayout value=a.box(false);value.setGravity(Gravity.RIGHT);
        EditText edit=a.field(clock?"HH:mm":"분",initial);
        edit.setBackground(null);edit.setTextSize(20);edit.setTextColor(a.ACCENT);
        edit.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.BOLD));
        edit.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);edit.setSingleLine(true);a.pad(edit,2,5);
        edit.setInputType(clock?(InputType.TYPE_CLASS_DATETIME|InputType.TYPE_DATETIME_VARIATION_TIME):InputType.TYPE_CLASS_NUMBER);
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(clock?5:4)});
        edit.setImeOptions(EditorInfo.IME_ACTION_DONE);edit.setSelectAllOnFocus(true);
        edit.setContentDescription(clock?"시간 직접 입력":"분 직접 입력");
        value.addView(edit,a.lp(a.dp(90),a.dp(36)));
        View underline=new View(a);underline.setBackgroundColor(a.LINE);value.addView(underline,a.lp(MATCH,a.dp(1)));
        row.addView(value,a.lp(WRAP,WRAP));
        if(!clock){TextView suffix=a.text("분",15,a.ACCENT,true);a.pad(suffix,3,0);row.addView(suffix);}
        TextView pencil=a.text("✎",20,a.MUTED,true);pencil.setGravity(Gravity.CENTER);
        a.tap(pencil,()->a.keyboard(edit));row.addView(pencil,a.lp(a.dp(30),a.dp(44)));
        a.tap(title,()->a.keyboard(edit));stack.addView(row,a.lp(MATCH,WRAP));
        return edit;
    }
    void update(EditText edit,String value,boolean[] syncing){
        syncing[0]=true;edit.setError(null);
        if(!value.contentEquals(edit.getText())){edit.setText(value);edit.setSelection(value.length());}
        syncing[0]=false;
    }
    static void minutes(MainActivity a,boolean lead,int current,IntConsumer accept){
        GlassPrompt p=new GlassPrompt(a,"알림 설정",lead?"미리 알림":"다시 알림 간격",false,true);
        int initial=Math.max(lead?0:1,Math.min(1440,current));
        WheelPicker hrs=new WheelPicker(a,"시간",0,24,initial/60,false,false,n->Integer.toString(n));
        WheelPicker mins=new WheelPicker(a,"분",0,59,initial%60,true,false,n->String.format(Locale.ROOT,"%02d",n));
        p.wheelRow(hrs,mins);
        EditText edit=p.direct(Integer.toString(initial),false);
        boolean[] syncing={false};
        Runnable fromWheels=()->{
            int n=WheelValues.duration(hrs.value,mins.value,lead);
            if(n/60!=hrs.value)hrs.setValue(n/60);
            if(n%60!=mins.value)mins.setValue(n%60);
            p.update(edit,Integer.toString(n),syncing);
        };
        hrs.changed=fromWheels;mins.changed=fromWheels;
        a.watch(edit,()->{
            if(syncing[0])return;
            Integer n=WheelValues.parseMinutes(edit.getText().toString(),lead);
            if(n!=null){hrs.setValue(n/60);mins.setValue(n%60);}
        });
        Runnable submit=()->{
            Integer n=WheelValues.parseMinutes(edit.getText().toString(),lead);
            if(n==null){edit.setError((lead?"0":"1")+"~1440분 사이로 입력해 주세요.");return;}
            p.dialog.dismiss();accept.accept(n);
        };
        edit.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;submit.run();return true;});
        p.buttons("적용",submit);p.dialog.show();
    }
    static void time(MainActivity a,LocalTime current,Consumer<LocalTime> accept){
        GlassPrompt p=new GlassPrompt(a,"시간","시간 선택",false,true);
        WheelPicker ampm=new WheelPicker(a,"오전/오후",0,1,current.getHour()/12,false,true,n->n==0?"오전":"오후");
        int h=current.getHour()%12;
        WheelPicker hrs=new WheelPicker(a,"시",1,12,h==0?12:h,true,false,n->String.format(Locale.ROOT,"%02d",n));
        WheelPicker mins=new WheelPicker(a,"분",0,59,current.getMinute(),true,false,n->String.format(Locale.ROOT,"%02d",n));
        p.wheelRow(ampm,hrs,mins);
        EditText edit=p.direct(WheelValues.clockText(current),true);
        boolean[] syncing={false};
        Runnable fromWheels=()->p.update(edit,WheelValues.clockText(WheelValues.clock(ampm.value,hrs.value,mins.value)),syncing);
        ampm.changed=fromWheels;hrs.changed=fromWheels;mins.changed=fromWheels;
        a.watch(edit,()->{
            if(syncing[0])return;
            LocalTime t=WheelValues.parseClock(edit.getText().toString());
            if(t!=null){ampm.setValue(t.getHour()/12);hrs.setValue(t.getHour()%12==0?12:t.getHour()%12);mins.setValue(t.getMinute());}
        });
        Runnable submit=()->{
            LocalTime chosen=WheelValues.parseClock(edit.getText().toString());
            if(chosen==null){edit.setError("00:00~23:59 사이로 입력해 주세요.");return;}
            p.dialog.dismiss();accept.accept(chosen);
        };
        edit.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;submit.run();return true;});
        p.buttons("적용",submit);p.dialog.show();
    }
    static void date(MainActivity a,LocalDate initial,Consumer<LocalDate> accept){
        GlassPrompt p=new GlassPrompt(a,"캘린더","날짜 선택",false);
        LinearLayout calendar=a.box(false);
        calendar.setBackground(a.round(a.FIELD,20));a.pad(calendar,7,6);
        p.stack.addView(calendar,a.lp(MATCH,WRAP));
        LocalDate[] chosen={initial};
        LinearLayout nav=a.box(true);
        TextView month=a.text(initial.getYear()+"년 "+initial.getMonthValue()+"월",16,a.INK,true);
        month.setGravity(Gravity.CENTER);
        DayGrid grid=new DayGrid(a,initial,true,java.util.Collections.emptySet(),d->{
            chosen[0]=d;month.setText(d.getYear()+"년 "+d.getMonthValue()+"월");
        });
        nav.addView(a.icon("이전",a.ACCENT,20,()->grid.select(chosen[0].minusMonths(1))),a.lp(a.dp(43),a.dp(44)));
        nav.addView(month,a.flex());
        nav.addView(a.icon("다음",a.ACCENT,20,()->grid.select(chosen[0].plusMonths(1))),a.lp(a.dp(43),a.dp(44)));
        calendar.addView(nav,a.lp(MATCH,WRAP));calendar.addView(grid,a.lp(MATCH,WRAP));
        p.stack.addView(a.action("오늘",a.ACCENT,()->grid.select(LocalDate.now())),a.lp(MATCH,WRAP));
        p.buttons("적용",()->{p.dialog.dismiss();accept.accept(chosen[0]);});
        p.dialog.show();
    }
}
