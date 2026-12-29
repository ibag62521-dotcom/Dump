package app.isol.dump;
import java.util.*;
public final class SheetCoverTest {
    static final class Panel {
        boolean visible=true,showing=true;
    }
    static SheetCover<Panel> cover(){return new SheetCover<>(p->p.visible,p->p.showing,(p,v)->p.visible=v);}
    public static void main(String[] args){
        Panel quick=new Panel(),alerts=new Panel(),hidden=new Panel();
        hidden.visible=false;
        SheetCover<Panel> time=cover();
        assert time.hide(Arrays.asList(quick,alerts,hidden))==2;
        assert !quick.visible&&!alerts.visible&&!hidden.visible;
        assert time.visibleCount()==0;
        assert time.hide(Arrays.asList(quick,alerts))==0;
        Panel nested=new Panel();
        SheetCover<Panel> nestedTime=cover();
        assert nestedTime.hide(Arrays.asList(quick,alerts,hidden,nested))==1;
        assert nestedTime.restore()==1&&nested.visible;
        assert !quick.visible&&!alerts.visible&&!hidden.visible;
        quick.showing=false;
        assert time.restore()==1&&alerts.visible&&!quick.visible&&!hidden.visible;
        assert time.restore()==0;
        System.out.println("SheetCover: hide all visible parents; restore only live parents and preserve prior hidden state");
    }
}
