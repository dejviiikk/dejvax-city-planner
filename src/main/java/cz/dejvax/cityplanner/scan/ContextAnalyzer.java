package cz.dejvax.cityplanner.scan;

import java.util.BitSet;

/** Immutable local evidence, then bounded component geometry. No inference propagates its own votes. */
final class ContextAnalyzer {
    private final Survey s;
    private final byte[] original;
    private final int[] queue;
    private final BitSet seen=new BitSet(), markingX=new BitSet(), markingZ=new BitSet();
    private final BitSet roofSeen=new BitSet();
    private int roofCursor,roofHead,roofTail,roofAnchors,roofSeed,roofApply=-1;
    private int index, accessIndex, accessHead, accessTail, hintIndex, cursor, head, tail, minX, maxX, minZ, maxZ, minY, maxY, apply=-1;
    private boolean parking;
    ContextAnalyzer(Survey survey) { s=survey;original=s.categories.clone();queue=new int[original.length]; }
    boolean step() {
        if(index<original.length){local(index++);return false;}
        if(roofs())return false;
        // Grow only narrow access segments, stopping where the public carriageway becomes wider.
        if(accessIndex<original.length){
            int i=accessIndex++;if(s.category(i)==Category.DRIVEWAY)queue[accessTail++]=i;return false;
        }
        if(accessHead<accessTail){
            int i=queue[accessHead++],w=s.bounds.width(),x=i%w,z=i/w;
            if(x>0)access(i-1);if(x+1<w)access(i+1);if(z>0)access(i-w);if(i+w<original.length)access(i+w);
            return false;
        }
        if(hintIndex<original.length){
            int i=hintIndex++;
            if(s.category(i)==Category.ROAD&&parkingPatch(i))set(i,Category.PARKING,65);
            return false;
        }
        if(apply>=0){
            int i=queue[apply++];
            if(parking && s.overrides[i]<0){s.categories[i]=(byte)Category.PARKING.ordinal();s.confidence[i]=65;}
            if(apply==tail){apply=-1;head=tail=0;}
            return false;
        }
        if(head<tail){
            int i=queue[head++],w=s.bounds.width(),x=i%w,z=i/w;
            minX=Math.min(minX,x);maxX=Math.max(maxX,x);minZ=Math.min(minZ,z);maxZ=Math.max(maxZ,z);
            minY=Math.min(minY,s.heights[i]);maxY=Math.max(maxY,s.heights[i]);
            if(Classifier.marking(s.surface[i])){markingX.set(x);markingZ.set(z);}
            if(x>0)add(i-1,i);if(x+1<w)add(i+1,i);if(z>0)add(i-w,i);if(i+w<original.length)add(i+w,i);
            if(head==tail){
                int width=maxX-minX+1,depth=maxZ-minZ+1;
                parking=width>=7&&depth>=7&&width<=depth*2&&depth<=width*2
                        &&tail>=width*depth*.8&&maxY-minY<=1&&markingX.cardinality()>=3&&markingZ.cardinality()>=3;
                apply=0;
            }
            return false;
        }
        if(cursor<original.length){
            int i=cursor++;
            if(!seen.get(i)&&s.category(i)==Category.ROAD&&SiteConstraints.known(s,i)){
                minX=maxX=i%s.bounds.width();minZ=maxZ=i/s.bounds.width();minY=maxY=s.heights[i];
                markingX.clear();markingZ.clear();add(i,i);
            }
            return false;
        }
        return true;
    }
    /** A hollow room's roof need not have three solid blocks in every interior column. */
    private boolean roofs(){
        if(roofApply>=0){
            int i=queue[roofApply++];if(s.overrides[i]<0)set(i,Category.BUILDING,70);
            if(roofApply==roofTail){roofApply=-1;roofHead=roofTail=0;}return true;
        }
        if(roofHead<roofTail){
            int i=queue[roofHead++],w=s.bounds.width(),x=i%w,z=i/w;
            if(s.categories[i]==Category.BUILDING.ordinal())roofAnchors++;
            if(x>0)roofAdd(i-1);if(x+1<w)roofAdd(i+1);if(z>0)roofAdd(i-w);if(i+w<original.length)roofAdd(i+w);
            if(roofHead==roofTail){
                if(roofAnchors>=8&&roofTail>=9&&roofTail<=4096&&roofAnchors>=roofTail*.12)roofApply=0;
                else roofHead=roofTail=0;
            }
            return true;
        }
        if(roofCursor<original.length){
            int i=roofCursor++;roofSeed=i;roofAnchors=0;roofAdd(i);return true;
        }
        return false;
    }
    private void roofAdd(int i){
        if(roofSeen.get(i)||!SiteConstraints.known(s,i)||Math.abs(s.heights[i]-s.heights[roofSeed])>2)return;
        Category type=Category.byId(original[i]);String id=s.surface[i];
        boolean material=Classifier.construction(id)||id.contains("stone")||id.endsWith("_concrete");
        if(type!=Category.BUILDING&&!material)return;
        if(type==Category.FENCE||Classifier.fence(id))return;
        roofSeen.set(i);queue[roofTail++]=i;
    }
    private void access(int i){
        if(s.category(i)!=Category.ROAD||s.overrides[i]>=0)return;
        int w=s.bounds.width(),x=i%w,z=i/w;
        int neighbors=(roadAt(x-1,z,i)?1:0)+(roadAt(x+1,z,i)?1:0)+(roadAt(x,z-1,i)?1:0)+(roadAt(x,z+1,i)?1:0);
        if(neighbors<3){
            set(i,Category.DRIVEWAY,60);queue[accessTail++]=i;
        }
    }
    private boolean markingAt(int x,int z){
        int w=s.bounds.width();return x>=0&&z>=0&&x<w&&z<s.bounds.depth()&&Classifier.marking(s.surface[z*w+x]);
    }
    /** Separate painted islands must repeat in two dimensions, unlike lane dashes or crosswalk stripes. */
    private boolean parkingPatch(int i){
        int w=s.bounds.width(),x=i%w,z=i/w,count=0,paved=0;double sx=0,sz=0,sxx=0,szz=0,sxz=0;
        if(x<6||z<6||x+6>=w||z+6>=s.bounds.depth())return false;
        for(int dz=-6;dz<=6;dz++)for(int dx=-6;dx<=6;dx++){
            int nx=x+dx,nz=z+dz,j=nz*w+nx;Category c=Category.byId(original[j]);
            if(SiteConstraints.known(s,j)&&Math.abs(s.heights[j]-s.heights[i])<=1&&(c==Category.ROAD||Classifier.marking(s.surface[j])))paved++;
            if(markingAt(nx,nz)&&!markingAt(nx-1,nz)&&!markingAt(nx,nz-1)){
                count++;sx+=dx;sz+=dz;sxx+=dx*dx;szz+=dz*dz;sxz+=dx*dz;
            }
        }
        if(paved<155||count<4)return false;
        double vx=sxx/count-sx*sx/count/count,vz=szz/count-sz*sz/count/count,cov=sxz/count-sx*sz/count/count;
        return vx>=4&&vz>=4&&vx*vz-cov*cov>=16;
    }
    private void add(int i,int from){
        if(!seen.get(i)&&s.category(i)==Category.ROAD&&SiteConstraints.known(s,i)&&Math.abs(s.heights[i]-s.heights[from])<=1){
            seen.set(i);queue[tail++]=i;
        }
    }
    private void local(int i){
        if(s.overrides[i]>=0||!SiteConstraints.known(s,i))return;
        int w=s.bounds.width(),x=i%w,z=i/w;Category type=Category.byId(original[i]);
        int paved=0,built=0,walks=0,valid=0,min=s.heights[i],max=min;
        for(int dz=-3;dz<=3;dz++)for(int dx=-3;dx<=3;dx++){
            int nx=x+dx,nz=z+dz;if(nx<0||nx>=w||nz<0||nz>=s.bounds.depth())continue;
            int j=nz*w+nx;if(!SiteConstraints.known(s,j))continue;
            valid++;min=Math.min(min,s.heights[j]);max=Math.max(max,s.heights[j]);
            Category c=Category.byId(original[j]);
            if(Math.abs(s.heights[j]-s.heights[i])<=1 && (c==Category.ROAD||c==Category.PARKING))paved++;
            if(c==Category.BUILDING&&Math.abs(s.heights[j]-s.heights[i])<=12)built++;
            if(c==Category.SIDEWALK&&Math.abs(s.heights[j]-s.heights[i])<=1)walks++;
        }
        if(type==Category.BUILDING){
            if(built<4)set(i,Category.OTHER,25);else s.confidence[i]=75;
        }else if(type==Category.ROAD){
            if(paved<4)set(i,Category.OTHER,25);
            else {
                s.confidence[i]=(byte)Math.max(s.confidence[i],60);
                boolean horizontal=roadAt(x-1,z,i)&&roadAt(x+1,z,i),vertical=roadAt(x,z-1,i)&&roadAt(x,z+1,i);
                if(built>=4 && paved<=14 && horizontal!=vertical)set(i,Category.DRIVEWAY,60);
            }
        }else if(type==Category.SIDEWALK){
            if(walks<3||paved<3)set(i,Category.OTHER,25);else s.confidence[i]=(byte)Math.max(s.confidence[i],65);
        }else if(Classifier.marking(s.surface[i])&&paved>=8){
            set(i,Category.ROAD,60);
        }else if(type==Category.LAND&&valid>=20&&max-min>=5){
            set(i,Category.HILL,60);
        }
    }
    private boolean roadAt(int x,int z,int from){
        int w=s.bounds.width();if(x<0||z<0||x>=w||z>=s.bounds.depth())return false;
        int i=z*w+x;return original[i]==Category.ROAD.ordinal()&&Math.abs(s.heights[i]-s.heights[from])<=1;
    }
    private void set(int i,Category type,int confidence){s.categories[i]=(byte)type.ordinal();s.confidence[i]=(byte)confidence;}
}
