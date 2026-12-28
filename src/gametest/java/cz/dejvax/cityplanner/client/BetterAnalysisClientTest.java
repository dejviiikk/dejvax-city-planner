package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.optimization.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;

/** Real client chunks and block tags; fixture construction runs only in a disposable test world. */
public final class BetterAnalysisClientTest implements FabricClientGameTest {
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().create()){
            world.getConnection().waitForChunksDownload();
            int[] corner=context.computeOnClient(c->new int[]{(c.player.blockPosition().getX()>>4<<4)-32,(c.player.blockPosition().getZ()>>4<<4)-32});
            int x0=corner[0],z0=corner[1];
            world.getServer().runOnServer(server->{
                var level=server.overworld();
                for(int z=0;z<64;z++)for(int x=0;x<96;x++){
                    for(int y=100;y<=114;y++)level.setBlock(new BlockPos(x0+x,y,z0+z),Blocks.AIR.defaultBlockState(),2);
                    net.minecraft.world.level.block.Block block=Blocks.GRASS_BLOCK;
                    if(x>=4&&x<=90&&z>=12&&z<=20)block=Blocks.CONCRETE.pick(DyeColor.BLACK);
                    if(x>=12&&x<=32&&z>=20&&z<=40)block=x%4==0&&z%4==0?Blocks.CONCRETE.pick(DyeColor.WHITE):Blocks.CONCRETE.pick(DyeColor.BLACK);
                    if((x==80&&z>=20&&z<=37)||(z==37&&x>=72&&x<=80))block=Blocks.CONCRETE.pick(DyeColor.BLACK);
                    if(x>=60&&x<=73&&z>=48&&z<=58)block=Blocks.WATER;
                    level.setBlock(new BlockPos(x0+x,100,z0+z),block.defaultBlockState(),2);
                    if(x>=64&&x<=71&&z>=34&&z<=41)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x0+x,y,z0+z),Blocks.BRICKS.defaultBlockState(),2);
                    if(x>=40&&x<=54&&z>=35&&z<=54)level.setBlock(new BlockPos(x0+x,104,z0+z),Blocks.OAK_LEAVES.defaultBlockState(),2);
                    if(((x==5||x==25)&&z>=45&&z<=60)||((z==45||z==60)&&x>=5&&x<=25))level.setBlock(new BlockPos(x0+x,101,z0+z),Blocks.OAK_FENCE.defaultBlockState(),2);
                    if(x>=82&&z>=45)for(int y=101;y<=100+x-82;y++)level.setBlock(new BlockPos(x0+x,y,z0+z),Blocks.DIRT.defaultBlockState(),2);
                }
            });
            world.getConnection().waitForClientboundPackets();
            context.waitFor(c->c.level.getBlockState(new BlockPos(x0+68,104,z0+38)).is(Blocks.BRICKS)
                    &&c.level.getBlockState(new BlockPos(x0+25,101,z0+60)).is(Blocks.OAK_FENCE));
            context.runOnClient(c->CityPlannerClient.INSTANCE.start(new ScanBounds(x0,z0,x0+95,z0+63,100,114)));
            context.waitFor(c->CityPlannerClient.INSTANCE.job.state()==ScanJob.State.COMPLETE,1200);
            context.waitFor(c->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null,1200);
            context.runOnClient(c->{
                Survey s=CityPlannerClient.INSTANCE.survey();
                require(s.missing.isEmpty(),"Mixed fixture chunks are missing");
                require(s.category(16*96+70)==Category.ROAD,"Wide road was not retained");
                require(s.category(30*96+22)==Category.PARKING,"Attached parking not recognized");
                require(s.category(38*96+68)==Category.BUILDING,"Coherent building not recognized");
                require(s.category(37*96+76)==Category.DRIVEWAY,"Driveway not propagated to its junction");
                require(s.category(40*96+45)==Category.FOREST,"Leaf block tags not preserved");
                require(s.category(52*96+65)==Category.WATER,"Water not recognized");
                require(SiteConstraints.protectedCells(s).get(50*96+15),"Enclosed parcel lost protection");
                require(RoadNetwork.analyze(s).plots().isEmpty(),"Mixed open terrain created artificial parcels");
                var proposals=CityPlannerClient.INSTANCE.optimization.report.proposals();
                require(proposals.size()<=3,"Mixed fixture created excessive recommendations: "+proposals.size());
                require(proposals.stream().noneMatch(p->p.problem()==CityProposal.Problem.UNUSED_LAND||p.problem()==CityProposal.Problem.ISOLATED_BUILDING),"Mixed fixture invented parking demand or missing access");
            });
            context.setScreen(TabletScreen::new);context.waitTicks(6);context.takeScreenshot("42-better-world-analysis");
            context.runOnClient(c->CityPlannerClient.INSTANCE.start(new ScanBounds(x0+4096,z0,x0+4191,z0+63,100,114)));
            context.waitFor(c->CityPlannerClient.INSTANCE.job.state()==ScanJob.State.COMPLETE);
            context.waitFor(c->!CityPlannerClient.INSTANCE.optimization.busy()&&CityPlannerClient.INSTANCE.optimization.report!=null);
            context.runOnClient(c->{
                require(CityPlannerClient.INSTANCE.survey().sampledCells()==0,"Unknown chunks became free terrain");
                require(CityPlannerClient.INSTANCE.optimization.report.proposals().isEmpty(),"Unknown world generated recommendations");
                require(CityPlannerClient.INSTANCE.planning.network.plots().isEmpty(),"Unknown world generated parcels");
            });
            context.waitTicks(6);context.takeScreenshot("43-unknown-world-no-recommendations");context.setScreen(()->null);
        }
    }
}
