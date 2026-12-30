package app.isol.dump;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Rect;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import static app.isol.dump.MainActivity.*;
import app.isol.dump.Records.Item;

/** Scoped to one rendered list, including the search results in their own sheet. */
final class MultiSelect {
    final MainActivity a;
    final LinearLayout header;
    final MotionSheet search;
    final LinkedHashMap<Long,Cell> cells=new LinkedHashMap<>();
    final Set<Long> checked=new LinkedHashSet<>();
    LinearLayout toolbar;
    Inbox attached;
    TextView count,all;
    Runnable releaseBack;
    boolean committing;

    MultiSelect(MainActivity a,LinearLayout header,MotionSheet search){
        this.a=a;this.header=header;this.search=search;
    }
    boolean active(){return toolbar!=null;}
    void reset(){exit();cells.clear();}
    void bindRow(LinearLayout parent,LinearLayout row,Item item,boolean home,Runnable open){
        Cell c=bind(row,(FrameLayout)row.getChildAt(0),item,false,open);
        // Only connect consecutive rows in the same section, never across a heading.
        int n=parent.getChildCount();
        if(n>=2){
            Cell previous=cells.get(parent.getChildAt(n-2).getTag());
            if(previous!=null&&previous.divider==parent.getChildAt(n-1)){
                c.above=previous;previous.below=c;previous.divider.setVisibility(View.VISIBLE);
            }
        }
        parent.addView(row,a.lp(MATCH,WRAP));
        c.divider=a.line(parent);
        ((LinearLayout.LayoutParams)c.divider.getLayoutParams()).setMargins(a.dp(home?49:54),0,a.dp(home?15:5),0);
        c.divider.setVisibility(View.GONE);
    }
    Cell bind(View row,FrameLayout icon,Item item,boolean hero,Runnable open){
        Cell c=new Cell(row,icon,item,hero);
        cells.put(item.id,c);
        View.OnLongClickListener hold=v->{
            if(!active())start();
            toggle(c);return true;
        };
        row.setOnLongClickListener(hold);
        if(icon.isClickable())icon.setOnLongClickListener(hold);
        a.tap(row,()->{if(active())toggle(c);else open.run();});
        return c;
    }
    final class Cell {
        final View row;
        final FrameLayout slot;
        final Item item;
        final boolean hero;
        final Drawable iconBackground;
        final CharSequence description;
        final boolean clickable;
        FrameLayout marker;
        Cell above,below;
        View divider;
        Drawable highlight;
        ValueAnimator fade;
        float progress;

        void setProgress(float value){
            progress=value;
            highlight.setAlpha(Math.round(255*value));
            updateDivider();
            if(above!=null)above.updateDivider();
        }
        void updateDivider(){
            // Keep the separator's space. Either neighbour can hide the shared line.
            divider.setAlpha(1f-Math.max(progress,below==null?0f:below.progress));
        }
        void highlight(boolean on,boolean animate){
            if(hero||(!on&&highlight==null))return;
            if(highlight==null){
                int inset=a.dp(3);
                int left=row.getPaddingLeft(),top=row.getPaddingTop();
                int right=row.getPaddingRight(),bottom=row.getPaddingBottom();
                highlight=new InsetDrawable(a.selectedGlass(16),0,inset,0,inset);
                highlight.setAlpha(0);
                row.setBackground(highlight);
                // InsetDrawable supplies padding of its own. Keep the text and touch target fixed.
                row.setPadding(left,top,right,bottom);
            }
            if(fade!=null){fade.cancel();fade=null;}
            float target=on?1f:0f;
            if(!animate||progress==target){
                setProgress(target);return;
            }
            fade=ValueAnimator.ofFloat(progress,target);
            fade.setDuration(on?190:150);fade.setInterpolator(ease);
            fade.addUpdateListener(v->setProgress((float)v.getAnimatedValue()));
            fade.start();
        }
        Cell(View row,FrameLayout slot,Item item,boolean hero){
            this.row=row;this.slot=slot;this.item=item;this.hero=hero;
            iconBackground=slot.getBackground();description=slot.getContentDescription();clickable=slot.isClickable();
        }
        void begin(){
            slot.getChildAt(0).setVisibility(View.INVISIBLE);slot.setBackground(null);
            slot.setContentDescription(null);slot.setClickable(false);slot.setLongClickable(false);
            marker=new FrameLayout(a);
            marker.addView(new Art.Symbol(a,"완료",hero?a.FILL:a.ACCENT),new FrameLayout.LayoutParams(a.dp(18),a.dp(18),Gravity.CENTER));
            int size=a.dp(hero?30:25);
            slot.addView(marker,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
            paint(false);
        }
        boolean canAnimate(){
            return ValueAnimator.areAnimatorsEnabled()&&row.getLocalVisibleRect(new Rect());
        }
        void paint(boolean animate){
            animate=animate&&canAnimate();
            boolean on=checked.contains(item.id);
            int fg=hero?WHITE:a.ACCENT;
            GradientDrawable circle=a.round(on?(hero?WHITE:a.FILL):(hero?0x44000000:0),20);
            if(!on)circle.setStroke(a.dp(1.6f),fg);
            marker.setBackground(on&&!hero?a.selectedGlass(20):circle);
            marker.getChildAt(0).setVisibility(on?View.VISIBLE:View.INVISIBLE);
            row.setSelected(on);
            highlight(on,animate);
            if(animate){
                marker.animate().cancel();marker.setScaleX(.86f);marker.setScaleY(.86f);
                marker.animate().scaleX(1).scaleY(1).setDuration(240).setInterpolator(spring).start();
            }
        }
        void end(){
            marker.animate().cancel();
            slot.removeView(marker);marker=null;
            slot.getChildAt(0).setVisibility(View.VISIBLE);
            slot.setBackground(iconBackground);slot.setContentDescription(description);
            slot.setClickable(clickable);slot.setLongClickable(clickable);
            row.setSelected(false);highlight(false,highlight!=null&&canAnimate());
        }
    }
    private void start(){
        toolbar=a.box(false);toolbar.setBackground(a.lens(26,false));
        LinearLayout actions=a.box(true);a.pad(actions,4,3);
        toolbar.addView(actions,a.lp(MATCH,WRAP));
        View close=a.icon("닫기",a.MUTED,23,this::exit);close.setContentDescription("선택 취소");
        actions.addView(close,a.lp(a.dp(44),a.dp(46)));
        count=a.text("",17,a.INK,true);count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        count.setMaxLines(1);count.setAutoSizeTextTypeUniformWithConfiguration(11,17,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        actions.addView(count,a.flex());
        all=a.action("전체 선택",a.MUTED,()->{
            if(checked.size()==cells.size()){exit();return;}
            for(Cell c:cells.values())if(checked.add(c.item.id))c.paint(true);
            update();
        });
        a.pad(all,6,6);all.setTextSize(14);actions.addView(all);
        View edit=a.icon("편집",a.ACCENT,20,this::edit);
        edit.setContentDescription("선택 편집");actions.addView(edit,a.lp(a.dp(46),a.dp(46)));
        View remove=a.icon("삭제",a.ACCENT,20,this::confirm);
        remove.setContentDescription("선택 삭제");actions.addView(remove,a.lp(a.dp(46),a.dp(46)));
        if(search==null){
            attached=a.inbox;
            if(attached!=null)attached.attach(toolbar);
            else actions.setMinimumHeight(header.getHeight());
            a.screen.addView(toolbar,0,a.lp(MATCH,WRAP));
        }else{
            a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(header.getWindowToken(),0);
            header.clearFocus();search.pin(toolbar);
        }
        header.setVisibility(View.GONE);
        for(Cell c:cells.values())c.begin();
        if(android.os.Build.VERSION.SDK_INT>=33)releaseBack=Back.register(a,search,this::exit);
        a.enter(toolbar,5);
    }
    private static class Back {
        static Runnable register(MainActivity a,Dialog dialog,Runnable exit){
            android.window.OnBackInvokedDispatcher d=dialog==null?a.getOnBackInvokedDispatcher():dialog.getOnBackInvokedDispatcher();
            android.window.OnBackInvokedCallback callback=exit::run;
            d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
            return ()->d.unregisterOnBackInvokedCallback(callback);
        }
    }
    void exit(){
        if(!active())return;
        if(releaseBack!=null){releaseBack.run();releaseBack=null;}
        for(Cell c:cells.values())c.end();
        checked.clear();
        if(toolbar.getParent()!=null)((ViewGroup)toolbar.getParent()).removeView(toolbar);
        if(attached!=null){attached.detach(toolbar);attached=null;}
        toolbar=null;header.setVisibility(View.VISIBLE);
    }
    private void toggle(Cell c){
        if(!checked.add(c.item.id))checked.remove(c.item.id);
        if(checked.isEmpty()){exit();return;}
        c.paint(true);update();
    }
    private void update(){
        count.setText(checked.size()+"개 선택");
        all.setText(checked.size()==cells.size()?"전체 해제":"전체 선택");
    }
    void rebind(){
        for(Cell c:cells.values())c.begin();
        update();
    }
    private void edit(){
        if(committing||checked.isEmpty())return;
        List<Item> items=new ArrayList<>();
        for(Long id:checked)items.add(cells.get(id).item);
        new BulkEditor(this,items);
    }
    void finish(Dialog dialog,Runnable onRefresh){
        dialog.setOnDismissListener(ignored->{
            if(a.isFinishing()||a.isDestroyed())return;
            committing=false;exit();
            Runnable refresh=()->{
                if(a.isFinishing()||a.isDestroyed())return;
                a.render(false);a.enter(a.body,7);onRefresh.run();
            };
            if(search!=null&&search.isShowing()){
                search.setOnDismissListener(d->refresh.run());search.dismiss();
            }else refresh.run();
        });
        dialog.dismiss();
    }
    private void confirm(){
        if(committing||checked.isEmpty())return;
        List<Long> ids=new ArrayList<>(checked);
        GlassPrompt p=new GlassPrompt(a,"삭제","기록 "+ids.size()+"개를 삭제할까요?",true);
        LinearLayout summary=a.box(false);summary.setBackground(a.tintedGlass(a.FIELD,18));a.pad(summary,14,10);
        for(int n=0;n<Math.min(ids.size(),3);n++){
            Item i=cells.get(ids.get(n)).item;
            TextView label=a.text(i.displayTitle(),16,a.INK,true);label.setSingleLine();label.setEllipsize(TextUtils.TruncateAt.END);
            summary.addView(label,a.lp(MATCH,WRAP));a.gap(summary,3);
            summary.addView(a.text(i.subtitle()+(i.saved?"  ·  보관됨":""),13,a.MUTED,false),a.lp(MATCH,WRAP));
            if(n+1<ids.size())a.gap(summary,10);
        }
        if(ids.size()>3)summary.addView(a.text("외 "+(ids.size()-3)+"개",14,a.MUTED,false));
        p.stack.addView(summary,a.lp(MATCH,WRAP));
        p.buttons("삭제",()->{
            if(committing||!active()||!p.dialog.isShowing())return;
            committing=true;
            List<Item> removed;
            try{removed=a.db.removeSelected(ids);}
            catch(android.database.sqlite.SQLiteException ex){committing=false;a.toast("삭제하지 못했어요. 다시 시도해 주세요.");return;}
            finish(p.dialog,()->{
                if(!removed.isEmpty())a.offerUndo("기록 "+removed.size()+"개를 삭제했어요",-1L,()->a.db.restoreSelected(removed));
            });
        });
        p.dialog.show();
    }
}
