package app.isol.dump;

import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.*;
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
        a=host;danger=destructive;
        stack=a.box(false);
        dialog=new MotionSheet(a,stack,true);
        dialog.setTitle(title);
        LinearLayout heading=a.box(true);
        FrameLayout badge=new FrameLayout(a);
        int tint=danger?(a.dark?0xffff96a0:0xffc3233c):a.ACCENT;
        badge.setBackground(a.round(danger?(a.dark?0x50ce4059:0x20ef405a):a.PALE,15));
        badge.addView(new Art.Symbol(a,symbol,tint),new FrameLayout.LayoutParams(a.dp(23),a.dp(23),Gravity.CENTER));
        heading.addView(badge,a.lp(a.dp(40),a.dp(40)));
        TextView caption=a.text(title,20,a.INK,true);a.pad(caption,10,2);
        heading.addView(caption,a.flex());
        if(title.equals("미리 알림")||title.equals("다시 알림 간격"))heading.addView(a.icon("닫기",a.MUTED,21,dialog::dismiss),a.lp(a.dp(42),a.dp(44)));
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
    static void minutes(MainActivity a,boolean lead,int current,IntConsumer accept){
        GlassPrompt p=new GlassPrompt(a,"알림 설정",lead?"미리 알림":"다시 알림 간격",false);
        int[] options=lead?new int[]{0,5,10,15,30,60,120,1440,-1}:new int[]{5,10,15,30,60,-1};
        boolean preset=false;
        for(int n:options)if(n==current)preset=true;
        LinearLayout input=a.box(true);
        EditText minutes=a.field("1~1440분",preset?"":String.valueOf(current));
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setSingleLine();minutes.setImeOptions(EditorInfo.IME_ACTION_DONE);
        minutes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        minutes.setContentDescription(lead?"몇 분 전":"몇 분 후");
        Runnable submit=()->{
            String raw=minutes.getText().toString();
            int n=raw.isEmpty()?0:Integer.parseInt(raw);
            if(n<1||n>1440){minutes.setError("1~1440분 사이로 입력해 주세요.");return;}
            p.dialog.dismiss();accept.accept(n);
        };
        minutes.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;submit.run();return true;});
        input.addView(minutes,a.flex());
        TextView suffix=a.text(lead?"분 전":"분 후",15,a.MUTED,true);a.pad(suffix,9,0);input.addView(suffix);
        TextView done=a.action("적용",WHITE,submit);done.setBackground(a.round(a.FILL,22));
        input.addView(done,a.lp(a.dp(72),WRAP));
        LinearLayout line=null;
        for(int k=0;k<options.length;k++){
            int n=options[k];
            if(k%3==0){
                line=a.box(true);
                p.stack.addView(line,a.lp(MATCH,WRAP));
            }else line.addView(new Space(a),a.lp(a.dp(8),1));
            boolean selected=n==current||n<0&&!preset;
            String value=n<0?"직접 입력":n==0?"정시만":n==1440?"하루 전":
                (n%60==0?n/60+"시간":n+"분")+(lead?" 전":" 후");
            TextView tile=a.action(value,selected?WHITE:a.INK,()->{
                if(n<0){
                    input.setVisibility(View.VISIBLE);a.enter(input,7);minutes.selectAll();a.keyboard(minutes);
                }else{p.dialog.dismiss();accept.accept(n);}
            });
            tile.setSelected(selected);tile.setTextSize(15);a.pad(tile,2,9);
            GradientDrawable bg=a.round(selected?a.FILL:a.FIELD,17);
            bg.setStroke(Math.max(1,a.dp(.6f)),selected?a.colors.tint(0x76ffe6e6):a.LINE);
            tile.setBackground(bg);
            line.addView(tile,a.flex());
            if(k%3==2&&k+1<options.length)a.gap(p.stack,8);
        }
        input.setPadding(0,a.dp(12),0,0);
        input.setVisibility(preset?View.GONE:View.VISIBLE);
        p.stack.addView(input,a.lp(MATCH,WRAP));
        p.dialog.show();
    }
    NumberPicker wheel(int min,int max,int value,String label){
        NumberPicker picker=new NumberPicker(a);
        picker.setMinValue(min);picker.setMaxValue(max);
        picker.setFormatter(n->String.format(Locale.ROOT,"%02d",n));
        picker.setValue(value);picker.setContentDescription(label);
        if(Build.VERSION.SDK_INT>=29){
            picker.setTextColor(a.INK);
            picker.setTextSize(a.dp(22));
        }
        return picker;
    }
    static void time(MainActivity a,LocalTime current,Consumer<LocalTime> accept){
        GlassPrompt p=new GlassPrompt(a,"시간","시간 선택",false);
        LinearLayout row=a.box(true);
        row.setBackground(a.round(a.FIELD,22));a.pad(row,12,4);
        NumberPicker hours=p.wheel(0,23,current.getHour(),"시");
        NumberPicker minutes=p.wheel(0,59,current.getMinute(),"분");
        row.addView(hours,new LinearLayout.LayoutParams(0,a.dp(155),1));
        row.addView(a.text(":",24,a.ACCENT,true));
        row.addView(minutes,new LinearLayout.LayoutParams(0,a.dp(155),1));
        p.stack.addView(row,a.lp(MATCH,WRAP));
        p.buttons("적용",()->{
            hours.clearFocus();minutes.clearFocus();
            LocalTime chosen=LocalTime.of(hours.getValue(),minutes.getValue());
            p.dialog.dismiss();accept.accept(chosen);
        });
        p.dialog.show();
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
