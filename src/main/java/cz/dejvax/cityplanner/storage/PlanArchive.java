package cz.dejvax.cityplanner.storage;

import cz.dejvax.cityplanner.Texts;

import com.google.gson.*;
import cz.dejvax.cityplanner.scan.Survey;
import cz.dejvax.cityplanner.planning.*;
import cz.dejvax.cityplanner.optimization.CityProposal;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Local approval is a planning decision only. Exports never contain executable building commands. */
public final class PlanArchive {
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public record Summary(Path path,String id,String title,String kind,String approvedAt,int changes) {}
    private final Path directory;
    private final String world;
    public PlanArchive(Path root,String world){this.world=world;directory=root.resolve(SurveyStore.key(world));}
    private JsonObject base(Survey survey,String kind,String title){
        JsonObject doc=new JsonObject();doc.addProperty("schemaVersion",1);doc.addProperty("format","dejvax-city-planner/road-builder-plan");
        doc.addProperty("producerModId","dejvax_city_planner");doc.addProperty("producerVersion","0.4.0-beta");
        doc.addProperty("id",UUID.randomUUID().toString());doc.addProperty("title",title);doc.addProperty("kind",kind);
        doc.addProperty("approvedAt",Instant.now().toString());doc.addProperty("planningOnly",true);doc.addProperty("demolitionAuthorized",false);
        JsonObject context=new JsonObject();context.addProperty("worldId",survey.worldKey);
        int colon=survey.worldKey.indexOf(':');String dimension=colon<0?"unknown":survey.worldKey.substring(colon+1);
        context.addProperty("dimension",dimension);context.addProperty("surveyCreatedAt",survey.createdAt);context.addProperty("surveyRevision",survey.revision);doc.add("context",context);
        doc.add("route",new JsonArray());return doc;
    }
    public Path approveRoad(Survey survey,RoadPlan plan,int variant,List<Integer> waypoints,String material)throws IOException{
        if(variant<0||variant>=plan.variants().size()||!plan.variants().get(variant).found())throw new IOException("Select a feasible variant");
        validateMaterial(material);var selected=plan.variants().get(variant);var doc=base(survey,"road",Texts.label(selected.objective().label));
        if(selected.points().size()<2||selected.points().size()>262144)throw new IOException("Route must contain 2–262144 points");
        doc.addProperty("width",plan.settings().width());doc.addProperty("heightReference","block-top-y");doc.addProperty("objective",selected.objective().name());
        JsonArray route=new JsonArray();for(var p:selected.points())route.add(point(p.x(),p.y(),p.z()));doc.add("route",route);
        JsonArray via=new JsonArray();for(int i:waypoints){if(i<0||i>=survey.bounds.size())throw new IOException("Waypoint outside survey");via.add(point(survey.bounds.x(i),survey.heights[i]+1.0,survey.bounds.z(i)));}doc.add("waypoints",via);
        doc.addProperty("length",selected.metrics().length());doc.addProperty("maxSlopePercent",selected.metrics().maxSlopePercent());
        if(!material.isBlank()){JsonObject profile=new JsonObject();profile.addProperty("asphalt",material);doc.add("materialProfile",profile);}
        return save(doc);
    }
    public Path approveProposal(Survey survey,CityProposal.Preview preview)throws IOException{
        if(!preview.feasible()||preview.changes().isEmpty())throw new IOException("Proposal does not satisfy the configured constraints");
        var doc=base(survey,"reconstruction",Texts.label(preview.proposal().solution().label));doc.addProperty("reason",preview.proposal().reason());doc.addProperty("width",1);
        doc.addProperty("heightReference","block-top-y");JsonArray cells=new JsonArray();
        for(var c:preview.changes()){JsonObject cell=point(survey.bounds.x(c.index()),c.y(),survey.bounds.z(c.index()));cell.addProperty("beforeCategory",survey.category(c.index()).name());cell.addProperty("afterCategory",c.category().name());cell.addProperty("beforeDirection",survey.roadDirections[c.index()]);cell.addProperty("afterDirection",c.direction());cells.add(cell);}doc.add("changes",cells);
        doc.addProperty("limitation",preview.limitation());return save(doc);
    }
    private static JsonObject point(int x,double y,int z){if(!Double.isFinite(y))throw new IllegalArgumentException("Invalid height");var p=new JsonObject();p.addProperty("x",x);p.addProperty("y",y);p.addProperty("z",z);return p;}
    public static void validateMaterial(String id)throws IOException{if(!id.isBlank()&&(id.length()>256||!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")))throw new IOException("Use an exact registry ID for material");}
    private Path save(JsonObject doc)throws IOException{
        String text=JSON.toJson(doc);if(text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>16_777_216)throw new IOException("Planning record exceeds 16 MiB");
        Files.createDirectories(directory);Path target=directory.resolve("plan-"+doc.get("id").getAsString()+".json");write(target,text);return target;
    }
    private static void write(Path target,String text)throws IOException{
        Path temp=Files.createTempFile(target.toAbsolutePath().getParent(),"plan-",".tmp");
        try{Files.writeString(temp,text);try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
    public List<Summary> list()throws IOException{
        if(!Files.isDirectory(directory))return List.of();List<Summary> out=new ArrayList<>();
        try(var stream=Files.list(directory)){for(var p:stream.filter(p->p.getFileName().toString().matches("plan-[a-f0-9-]{36}\\.json")).limit(1000).toList()){
            try{var doc=read(p);out.add(new Summary(p,doc.get("id").getAsString(),doc.get("title").getAsString(),doc.get("kind").getAsString(),doc.get("approvedAt").getAsString(),doc.has("changes")?doc.getAsJsonArray("changes").size():doc.getAsJsonArray("route").size()));}catch(IOException ignored){/* A broken record cannot hide intact approvals. */}
        }}out.sort(Comparator.comparing(Summary::approvedAt).reversed());return List.copyOf(out);
    }
    public JsonObject read(Path path)throws IOException{
        if(!path.toAbsolutePath().normalize().getParent().equals(directory.toAbsolutePath().normalize())||Files.size(path)>16_777_216)throw new IOException("Invalid archive path or size");
        try{var doc=JsonParser.parseString(Files.readString(path)).getAsJsonObject();if(doc.get("schemaVersion").getAsInt()!=1||!doc.get("format").getAsString().equals("dejvax-city-planner/road-builder-plan")||!world.equals(doc.getAsJsonObject("context").get("worldId").getAsString())||!doc.get("planningOnly").getAsBoolean()||doc.get("demolitionAuthorized").getAsBoolean())throw new IOException("Invalid planning archive");
            if(!doc.get("id").getAsString().matches("[a-f0-9-]{36}")||!Set.of("road","reconstruction").contains(doc.get("kind").getAsString())||doc.get("title").getAsString().length()>512)throw new IOException("Invalid record identity");
            Instant.parse(doc.get("approvedAt").getAsString());doc.getAsJsonArray("route").size();if(doc.get("kind").getAsString().equals("reconstruction"))doc.getAsJsonArray("changes").size();
            return doc;}catch(RuntimeException e){throw new IOException("Invalid planning archive",e);}
    }
    public Path export(Path source,Path exportRoot)throws IOException{
        var doc=read(source);Files.createDirectories(exportRoot);String id=doc.get("id").getAsString();
        if(!id.matches("[a-f0-9-]{36}"))throw new IOException("Invalid plan ID");
        Path target=exportRoot.resolve("city-planner-"+id+".json");write(target,JSON.toJson(doc));return target;
    }
}
