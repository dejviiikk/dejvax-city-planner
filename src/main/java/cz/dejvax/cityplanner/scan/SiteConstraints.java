package cz.dejvax.cityplanner.scan;

import java.util.*;
import java.util.concurrent.CancellationException;

/** Derived protection, separate from the owner's editable and persisted protection mask. */
public final class SiteConstraints {
    private SiteConstraints() {}
    public static boolean known(Survey s, int i) {
        return s.heights[i] != Short.MIN_VALUE && s.category(i) != Category.UNKNOWN && s.category(i) != Category.EMPTY;
    }
    public static BitSet protectedCells(Survey s) {
        int w=s.bounds.width(), d=s.bounds.depth(), n=s.bounds.size();
        BitSet barriers=new BitSet(n), outside=new BitSet(n), result=(BitSet)s.protectedLand.clone();
        for(int i=0;i<n;i++) {
            if((i&1023)==0)cancel();
            if(s.category(i)==Category.FENCE || Classifier.fence(s.surface[i])) barriers.set(i);
        }
        if(barriers.isEmpty())return result;
        int[] queue=new int[n];int head=0,tail=0;
        // Unknown cells are exterior too: incomplete enclosures never imply an owned parcel.
        for(int i=0;i<n;i++)if(!barriers.get(i) && (i%w==0||i%w==w-1||i/w==0||i/w==d-1||!known(s,i))) {
            outside.set(i);queue[tail++]=i;
        }
        while(head<tail) {
            int i=queue[head++];if((head&1023)==0)cancel();
            if(i%w>0)tail=visit(i-1,barriers,outside,queue,tail);
            if(i%w+1<w)tail=visit(i+1,barriers,outside,queue,tail);
            if(i>=w)tail=visit(i-w,barriers,outside,queue,tail);
            if(i+w<n)tail=visit(i+w,barriers,outside,queue,tail);
        }
        for(int i=0;i<n;i++)if(barriers.get(i)||!outside.get(i))result.set(i);
        return result;
    }
    private static int visit(int i,BitSet barriers,BitSet seen,int[] queue,int tail) {
        if(!barriers.get(i)&&!seen.get(i)){seen.set(i);queue[tail++]=i;}return tail;
    }
    private static void cancel(){if(Thread.currentThread().isInterrupted())throw new CancellationException();}
}
