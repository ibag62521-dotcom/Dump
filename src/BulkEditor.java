package app.isol.dump;

import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.IntConsumer;
import static app.isol.dump.MainActivity.*;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

final class BulkEditor {
    final MultiSelect scope;
    final MainActivity a;
    final List<Item> rows;
    final MotionSheet dialog;
    final LinearLayout fields;
    final TextView apply;
    final BulkEdit edit=new BulkEdit();
    final int[] counts=new int[4];
    static final String KEEP="기존 유지";

    BulkEditor(MultiSelect selection,List<Item> items){
        scope=selection;a=scope.a;rows=items;
        LinearLayout stack=a.box(false),top=a.box(true);
        dialog=new MotionSheet(a,stack);
        top.addView(a.text("일괄 편집",23,a.INK,true),a.flex());
        top.addView(a.icon("닫기",a.MUTED,22,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        stack.addView(top,a.lp(MATCH,WRAP));
        for(Item i:rows)counts[i.type]++;
        StringJoiner types=new StringJoiner(", ");
        for(int t:new int[]{EVENT,TASK,NOTE,COST})if(counts[t]>0)types.add(labels[t]+" "+counts[t]+"개");
        stack.addView(a.text(rows.size()+"개 선택  ·  "+types,14,a.MUTED,false),a.lp(MATCH,WRAP));
        fields=a.box(false);stack.addView(fields,a.lp(MATCH,WRAP));
        apply=a.action("",WHITE,this::save);apply.setBackground(a.round(a.FILL,26));
        apply.setMinHeight(a.dp(52));dialog.footer(apply);
        draw();dialog.show();
    }
    LinearLayout section(String title){
        a.gap(fields,14);
        TextView label=a.text(title,14,a.MUTED,true);a.pad(label,5,5);
        fields.addView(label,a.lp(MATCH,WRAP));a.gap(fields,2);
        return a.group(fields);
    }
    void field(LinearLayout card,String symbol,String title,String value,String hint,Runnable open){
        LinearLayout line=a.box(true);a.pad(line,5,6);line.setMinimumHeight(a.dp(53));
        FrameLayout badge=new FrameLayout(a);
        badge.setBackground(a.round(Palette.alpha(a.ACCENT,a.dark?41:22),11));
        badge.addView(new Art.Symbol(a,symbol,a.ACCENT),new FrameLayout.LayoutParams(a.dp(19),a.dp(19),Gravity.CENTER));
        line.addView(badge,a.lp(a.dp(33),a.dp(33)));
        TextView name=a.text(title,16,a.INK,true);a.pad(name,9,1);
        line.addView(name,a.flex());
        TextView right=a.text(value!=null?value:hint,14,value!=null?a.ACCENT:a.MUTED,value!=null);
        right.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);right.setMaxWidth(a.dp(134));a.pad(right,5,2);
        line.addView(right);
        line.addView(new Art.Symbol(a,"다음",a.MUTED),a.lp(a.dp(16),a.dp(16)));
        a.tap(line,open);card.addView(line,a.lp(MATCH,WRAP));
    }
    String only(int count){return count==rows.size()?KEEP:count+"개만";}
    void draw(){
        fields.removeAllViews();
        int scheduled=0,timed=0,tasks=0,changed=0;
        for(Item i:rows){
            if(edit.schedule(i))scheduled++;
            if(edit.hasTime(i))timed++;
            if(edit.target(i)==TASK)tasks++;
            if(!i.matches(edit.project(i)))changed++;
        }
        LinearLayout dates=section(scheduled>0?"날짜와 알림":"날짜");
        field(dates,"캘린더","날짜",edit.day==null?null:edit.day.getYear()==a.today.getYear()?edit.day.format(a.dateFmt):edit.day.toString(),KEEP,this::date);
        if(scheduled>0){
            field(dates,"시간","시간",edit.clock==null?null:edit.clock.isEmpty()?"시간 해제":edit.clock,only(scheduled),this::time);
            String summary=edit.rule==null?null:edit.rule.isEmpty()?"기본 설정":new Reminder(edit.rule).summary();
            field(dates,"알림 설정","알림",timed==0?null:summary,timed==0?"시간 설정 필요":only(timed),this::reminders);
        }
        LinearLayout states=section("분류와 상태");
        int costs=counts[COST];
        if(costs<rows.size())field(states,"분류","카테고리",edit.type==null?null:labels[edit.type],costs>0?"지출 제외":KEEP,this::category);
        if(costs>0)field(states,"wallet","지출 분류",edit.expense==null?null:edit.expense.isEmpty()?"자동 추천":ExpenseIcons.ALL.get(edit.expense).group,only(costs),this::expense);
        if(tasks>0)field(states,"할 일","완료 상태",edit.done==null?null:edit.done?"완료":"미완료",
            tasks==rows.size()?KEEP:"할 일 "+tasks+"개만",()->choose("할 일","완료 상태",new String[]{KEEP,"완료로 표시","미완료로 표시"},n->{
                edit.done=n==0?null:Boolean.valueOf(n==1);draw();
            }));
        field(states,"보관함","보관 여부",edit.saved==null?null:edit.saved?"보관":"보관 해제",KEEP,
            ()->choose("보관함","보관 여부",new String[]{KEEP,"보관하기","보관 해제"},n->{
                edit.saved=n==0?null:Boolean.valueOf(n==1);draw();
            }));
        if(edit.type!=null&&edit.type==NOTE&&counts[EVENT]+counts[TASK]>0)note("메모로 바꾸면 시간, 알림, 완료 상태가 사라져요.");
        else if(edit.clock!=null&&edit.clock.isEmpty()&&scheduled>0)note("시간을 해제하면 해당 기록의 알림이 울리지 않아요.");
        else if(edit.rule!=null&&timed>0)note("시간이 있는 일정과 할 일 "+timed+"개에 알림 설정을 적용해요. 보관하거나 완료한 기록은 울리지 않아요.");
        apply.setText((changed==0?rows.size():changed)+"개 기록에 적용");
        apply.setEnabled(changed>0);apply.setAlpha(changed>0?1f:.48f);
    }
    void note(String value){
        TextView message=a.text(value,13,a.MUTED,false);a.pad(message,6,7);fields.addView(message,a.lp(MATCH,WRAP));
    }
    void choose(String icon,String title,String[] names,IntConsumer pick){
        GlassPrompt p=new GlassPrompt(a,icon,title,false);
        LinearLayout card=a.group(p.stack);
        for(int j=0;j<names.length;j++){
            final int index=j;
            TextView option=a.action(names[j],j==0?a.MUTED:a.INK,()->{
                p.dialog.setOnDismissListener(d->{if(dialog.isShowing())pick.accept(index);});
                p.dialog.dismiss();
            });
            if(j==0)option.setBackground(a.round(Palette.alpha(a.ACCENT,a.dark?32:17),15));
            card.addView(option,a.lp(MATCH,WRAP));
        }
        p.dialog.show();
    }
    void date(){
        Runnable picker=()->GlassPrompt.date(a,edit.day==null?rows.get(0).day:edit.day,d->{edit.day=d;draw();});
        if(edit.day==null)picker.run();
        else choose("캘린더","날짜",new String[]{KEEP,"날짜 선택"},n->{if(n==0){edit.day=null;draw();}else picker.run();});
    }
    void time(){
        choose("시간","시간",new String[]{KEEP,"시간 선택","시간 해제"},n->{
            if(n!=1){edit.clock=n==0?null:"";if(n==2)edit.rule=null;draw();return;}
            String initial=edit.clock;
            if(initial==null)for(Item i:rows)if(edit.hasTime(i)){initial=i.time;break;}
            LocalTime start=initial==null||initial.isEmpty()?LocalTime.of(9,0):LocalTime.parse(initial);
            GlassPrompt.time(a,start,t->{edit.clock=t.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));draw();});
        });
    }
    void reminders(){
        String common=null;
        for(Item i:rows)if(edit.hasTime(i)){
            if(common==null)common=i.rule;
            else if(!common.equals(i.rule)){common="";break;}
        }
        if(common==null){a.toast("먼저 알림을 받을 시간을 선택해 주세요.");time();return;}
        final String initial=edit.rule!=null?edit.rule:common;
        Runnable open=()->a.alertSheet=new AlertSheet(a,dialog,initial,r->{edit.rule=r;draw();});
        if(edit.rule==null)open.run();
        else choose("알림 설정","알림",new String[]{KEEP,"알림 설정"},n->{if(n==0){edit.rule=null;draw();}else open.run();});
    }
    void category(){
        choose("분류","카테고리",new String[]{KEEP,labels[NOTE],labels[EVENT],labels[TASK]},n->{
            edit.type=n==0?null:Integer.valueOf(n-1);
            if(n==NOTE+1){edit.clock=null;edit.rule=null;}
            if(n!=TASK+1)edit.done=null;
            draw();
        });
    }
    void expense(){
        List<String> keys=new ArrayList<>(Arrays.asList("meal","bus","bag","health","case","house","wallet"));
        List<String> names=new ArrayList<>(Arrays.asList(KEEP,"자동 추천"));
        for(String key:keys)names.add(ExpenseIcons.ALL.get(key).group);
        choose("wallet","지출 분류",names.toArray(new String[0]),n->{edit.expense=n==0?null:n==1?"":keys.get(n-2);draw();});
    }
    void save(){
        if(scope.committing||!scope.active()||!dialog.isShowing())return;
        scope.committing=true;
        Records.Changes result;
        try{result=a.db.editSelected(rows,edit);}
        catch(android.database.sqlite.SQLiteException ex){scope.committing=false;a.toast("저장하지 못했어요. 다시 시도해 주세요.");return;}
        scope.finish(dialog,()->{
            if(result==null){a.toast("선택한 기록이 변경됐어요. 다시 선택해 주세요.");return;}
            if(result.after.isEmpty())return;
            a.offerUndo("기록 "+result.after.size()+"개를 편집했어요",-1L,()->{
                if(!a.db.undoSelected(result))a.toast("그사이 기록이 변경돼서 취소할 수 없어요.");
            });
            for(Item i:result.after)if(i.timed()&&Alerts.rule(a,i.rule).enabled){a.afterSave(i);break;}
        });
    }
}
