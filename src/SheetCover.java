package app.isol.dump;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Temporarily hide visible parent panels without changing their layout, data or decor alpha. */
final class SheetCover<T> {
    private final List<T> hidden=new ArrayList<>();
    private final Predicate<T> visible,showing;
    private final BiConsumer<T,Boolean> visibility;
    SheetCover(Predicate<T> visible,Predicate<T> showing,BiConsumer<T,Boolean> visibility){
        this.visible=visible;this.showing=showing;this.visibility=visibility;
    }
    int hide(Iterable<T> parents){
        int count=0;
        for(T parent:parents)if(showing.test(parent)&&visible.test(parent)){
            hidden.add(parent);visibility.accept(parent,false);count++;
        }
        return count;
    }
    int visibleCount(){
        int count=0;
        for(T parent:hidden)if(visible.test(parent))count++;
        return count;
    }
    int restore(){
        int count=0;
        for(T parent:hidden)if(showing.test(parent)){
            visibility.accept(parent,true);count++;
        }
        hidden.clear();return count;
    }
}
