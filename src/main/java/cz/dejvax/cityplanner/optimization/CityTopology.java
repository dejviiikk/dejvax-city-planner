package cz.dejvax.cityplanner.optimization;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.RoadNetwork;
import java.util.*;
import java.util.concurrent.CancellationException;

/** Graph and width data are derived from survey cells, never from mutable Minecraft objects. */
final class CityTopology {
    final Survey s;
    final int w, d, n;
    final boolean[] roads, skeleton;
    final int[] components, widths, nearestRoad, access, queue;
    CityTopology(Survey s) {
        this.s = s; w = s.bounds.width(); d = s.bounds.depth(); n = s.bounds.size();
        roads = new boolean[n]; components = new int[n]; widths = new int[n]; queue = new int[n];
        nearestRoad = new int[n]; access = new int[n]; Arrays.fill(components,-1); Arrays.fill(nearestRoad,-1); Arrays.fill(access,-1);
        for(int i=0;i<n;i++) roads[i] = RoadNetwork.recognizedRoad(s,i);
        int group=0;
        for(int seed=0;seed<n;seed++) if(roads[seed] && components[seed]<0) {
            cancel(); int head=0,tail=1;queue[0]=seed;components[seed]=group;
            while(head<tail) { int i=queue[head++]; if((head&1023)==0)cancel();
                for(int j:neighbors(i)) if(roads[j] && components[j]<0 && Math.abs(s.heights[i]-s.heights[j])<=1) {components[j]=group;queue[tail++]=j;}
            } group++;
        }
        skeleton = RoadNetwork.skeleton(s);
        int head=0,tail=0;
        for(int i=0;i<n;i++) if(roads[i]) {nearestRoad[i]=i;access[i]=0;queue[tail++]=i;}
        while(head<tail) {
            int i=queue[head++];if((head&1023)==0)cancel();
            for(int j:neighbors(i)) if(access[j]<0 && known(j) && walkable(j) && walkable(i) && Math.abs(s.heights[i]-s.heights[j])<=1) {
                nearestRoad[j]=nearestRoad[i];access[j]=access[i]+1;queue[tail++]=j;
            }
        }
        for(int i=0;i<n;i++) if(skeleton[i]) {
            int x=i%w,z=i/w;
            int horizontal=1,vertical=1;
            for(int dx=1;x+dx<w && roads[i+dx];dx++) horizontal++;
            for(int dx=1;x-dx>=0 && roads[i-dx];dx++) horizontal++;
            for(int dz=1;z+dz<d && roads[i+dz*w];dz++) vertical++;
            for(int dz=1;z-dz>=0 && roads[i-dz*w];dz++) vertical++;
            widths[i]=Math.min(horizontal,vertical);
        }
    }
    static void cancel() { if(Thread.currentThread().isInterrupted()) throw new CancellationException(); }
    boolean known(int i) { return s.heights[i]!=Short.MIN_VALUE && s.category(i)!=Category.UNKNOWN && s.category(i)!=Category.EMPTY; }
    boolean walkable(int i) { var c=s.category(i);return c==Category.ROAD||c==Category.PARKING||c==Category.SIDEWALK||c==Category.DRIVEWAY; }
    int[] neighbors(int i) {
        int[] out=new int[4];int count=0,x=i%w,z=i/w;
        if(x>0)out[count++]=i-1;if(x+1<w)out[count++]=i+1;if(z>0)out[count++]=i-w;if(z+1<d)out[count++]=i+w;
        return Arrays.copyOf(out,count);
    }
    int[] adjacent8(int i) {
        int[] out=new int[8];int count=0,x=i%w,z=i/w;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
            if((dx!=0||dz!=0)&&x+dx>=0&&x+dx<w&&z+dz>=0&&z+dz<d)out[count++]=i+dz*w+dx;
        return Arrays.copyOf(out,count);
    }
    double gap(int a,int b) { return Math.hypot(a%w-b%w,a/w-b/w); }
    boolean boundary(int i) {
        int x=i%w,z=i/w;if(x<=1||z<=1||x>=w-2||z>=d-2)return true;
        for(int j:adjacent8(i))if(!known(j))return true;return false;
    }
    int nearest(int start, java.util.function.IntPredicate accept, int limit) {
        int result=-1;double best=limit+0.001;
        int x=start%w,z=start/w;
        for(int dz=-limit;dz<=limit;dz++)for(int dx=-limit;dx<=limit;dx++) {
            if(x+dx<0||x+dx>=w||z+dz<0||z+dz>=d)continue;
            int j=start+dz*w+dx;double distance=Math.hypot(dx,dz);
            if(distance<best && accept.test(j)) {result=j;best=distance;}
        }return result;
    }
    int[] distances(int start, boolean directed, byte[] directions) {
        int[] distances=new int[n];Arrays.fill(distances,-1);
        int head=0,tail=1;queue[0]=start;distances[start]=0;
        while(head<tail) {
            int i=queue[head++];if((head&1023)==0)cancel();
            for(int j:neighbors(i))if(roads[j]&&distances[j]<0&&Math.abs(s.heights[i]-s.heights[j])<=1
                    &&(!directed||allows(i,j,directions))) {distances[j]=distances[i]+1;queue[tail++]=j;}
        }return distances;
    }
    boolean allows(int i,int j,byte[] directions) {
        int dx=j%w-i%w,dz=j/w-i/w;
        byte direction=(byte)(dx>0?1:dz>0?2:dx<0?3:4);
        return (directions[i]==0||directions[i]==direction)&&(directions[j]==0||directions[j]==direction);
    }
}
