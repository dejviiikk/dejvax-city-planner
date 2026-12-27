package cz.dejvax.cityplanner.scan;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Exact registry IDs. Snapshot the palette at scan start, so reloads never alter a running scan. */
public record BlockPalette(Set<String> roads,Set<String> sidewalks,Set<String> signs) {
    public BlockPalette {
        roads=validated(roads);sidewalks=validated(sidewalks);signs=validated(signs);
        if(!Collections.disjoint(roads,sidewalks)||!Collections.disjoint(roads,signs)||!Collections.disjoint(sidewalks,signs))throw new IllegalArgumentException("An ID belongs to multiple categories");
    }
    private static Set<String> validated(Set<String> ids){
        if(ids.size()>4096)throw new IllegalArgumentException("Too many palette entries");
        for(String id:ids)if(id.length()>256||!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Invalid block ID: "+id);
        return Set.copyOf(ids);
    }
    public static BlockPalette defaults(){
        Set<String> roads=new TreeSet<>(),walks=new TreeSet<>(),signs=new TreeSet<>();
        for(String shade:List.of("dark","standard","light"))for(String kind:List.of("asphalt","white_marking","yellow_marking","crosswalk","stop_line","turn_arrow"))roads.add("dejvax_road_builder:"+kind+"_"+shade);
        roads.add("dejvax_road_builder:storm_drain");
        for(String block:List.of("curb","sidewalk_tiles","traffic_island","median_strip"))walks.add("dejvax_road_builder:"+block);
        // Verified against Dejvax Road Signs registry, not guessed from its repository slug.
        try(var stream=BlockPalette.class.getResourceAsStream("/cityplanner-dejvax-signs.json")){
            if(stream==null)throw new IllegalStateException("Missing built-in signs palette");
            for(var id:JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray())signs.add(id.getAsString());
        }catch(IOException e){throw new IllegalStateException(e);}
        return new BlockPalette(roads,walks,signs);
    }
    public static BlockPalette load(Path path)throws IOException{
        if(!Files.exists(path)){var defaults=defaults();defaults.save(path);return defaults;}
        if(Files.size(path)>262144)throw new IOException("Palette is too large");
        try{
            var root=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if(root.get("schemaVersion").getAsInt()!=1)throw new IOException("Unsupported palette schema");
            return new BlockPalette(read(root,"roads"),read(root,"sidewalks"),read(root,"signs"));
        }catch(RuntimeException e){throw new IOException("Invalid block palette",e);}
    }
    private static Set<String> read(JsonObject root,String key){Set<String> ids=new TreeSet<>();for(var id:root.getAsJsonArray(key))ids.add(id.getAsString());return ids;}
    public void save(Path path)throws IOException{
        JsonObject root=new JsonObject();root.addProperty("schemaVersion",1);
        for(var entry:Map.of("roads",roads,"sidewalks",sidewalks,"signs",signs).entrySet()){
            JsonArray array=new JsonArray();entry.getValue().stream().sorted().forEach(array::add);root.add(entry.getKey(),array);
        }
        Files.createDirectories(path.toAbsolutePath().getParent());Files.writeString(path,new GsonBuilder().setPrettyPrinting().create().toJson(root));
    }
    public Category explicit(String id){return signs.contains(id)?Category.SIGN:roads.contains(id)?Category.ROAD:sidewalks.contains(id)?Category.SIDEWALK:null;}
}
