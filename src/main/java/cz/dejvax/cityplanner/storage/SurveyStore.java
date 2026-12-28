package cz.dejvax.cityplanner.storage;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.optimization.CityProposal;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

/** Versioned, bounded binary format. Never Java object deserialization. */
public final class SurveyStore {
    private static final int MAGIC = 0x44435031;
    private final Path directory;
    public SurveyStore(Path root, String worldKey) { directory = root.resolve(key(worldKey)); }
    public static String key(String identity) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(identity.getBytes(java.nio.charset.StandardCharsets.UTF_8))).substring(0, 24); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public Path save(Survey survey) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve("survey-" + survey.createdAt + ".dcp.gz");
        Path temporary = Files.createTempFile(directory, "survey-", ".tmp");
        try {
            try (var out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(temporary)))) {
                out.writeInt(MAGIC); out.writeInt(3); out.writeUTF(survey.worldKey); out.writeLong(survey.createdAt);
                var b = survey.bounds;
                for (int v : new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ(), b.minY(), b.maxY()}) out.writeInt(v);
                out.writeInt(survey.visited);
                for (int i = 0; i < b.size(); i++) {
                    out.writeShort(survey.heights[i]); out.writeByte(survey.categories[i]); out.writeByte(survey.confidence[i]);
                    out.writeByte(survey.overrides[i]); out.writeUTF(survey.surface[i]);
                }
                out.writeInt(survey.missing.size());
                for (var c : survey.missing) { out.writeInt(c.x()); out.writeInt(c.z()); }
                byte[] protectedCells = survey.protectedLand.toByteArray();
                out.writeInt(protectedCells.length); out.write(protectedCells);
                out.writeInt(survey.roadDirections.length);out.write(survey.roadDirections);
            }
            try { Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING); }
            return target;
        } finally { Files.deleteIfExists(temporary); }
    }
    public List<Path> list() throws IOException {
        if (!Files.isDirectory(directory)) return List.of();
        try (var files = Files.list(directory)) {
            return files.filter(p -> p.getFileName().toString().matches("survey-[0-9]+\\.dcp\\.gz"))
                    .sorted(Comparator.reverseOrder()).toList();
        }
    }
    public Survey load(Path path, String expectedWorld) throws IOException {
        if (!path.toAbsolutePath().normalize().getParent().equals(directory.toAbsolutePath().normalize())) throw new IOException("Neplatná cesta průzkumu.");
        try (var in = new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))) {
            if (in.readInt() != MAGIC) throw new IOException("Nepodporovaný formát průzkumu.");
            int version = in.readInt();
            if (version < 1 || version > 3) throw new IOException("Nepodporovaný formát průzkumu.");
            String world = in.readUTF();
            if (!world.equals(expectedWorld)) throw new IOException("Průzkum patří jinému světu nebo dimenzi.");
            long created = in.readLong();
            ScanBounds b;
            try { b = new ScanBounds(in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt()); }
            catch (IllegalArgumentException e) { throw new IOException("Poškozené hranice průzkumu.", e); }
            Survey s = new Survey(b, world, created); s.visited = in.readInt();
            if (s.visited < 0 || s.visited > b.size()) throw new IOException("Neplatný průběh.");
            for (int i = 0; i < b.size(); i++) {
                s.heights[i] = in.readShort(); s.categories[i] = in.readByte(); s.confidence[i] = in.readByte(); s.overrides[i] = in.readByte();
                s.surface[i] = in.readUTF();
                if (s.categories[i] < 0 || s.categories[i] >= Category.values().length || s.overrides[i] < -1 || s.overrides[i] >= Category.values().length
                        || s.confidence[i] < 0 || s.confidence[i] > 100 || s.surface[i].length() > 512
                        || (s.heights[i] != Short.MIN_VALUE && (s.heights[i] < b.minY() || s.heights[i] > b.maxY())))
                    throw new IOException("Poškozená data průzkumu.");
            }
            int count = in.readInt();
            int maxChunks = ((b.width() + 30) / 16) * ((b.depth() + 30) / 16);
            if (count < 0 || count > maxChunks) throw new IOException("Neplatný počet chunků.");
            for (int i = 0; i < count; i++) {
                int x = in.readInt(), z = in.readInt();
                if (x < (b.minX() >> 4) || x > (b.maxX() >> 4) || z < (b.minZ() >> 4) || z > (b.maxZ() >> 4)) throw new IOException("Chunk mimo oblast.");
                s.missing.add(new Survey.MissingChunk(x, z));
            }
            if (version >= 2) {
                int bytes = in.readInt();
                if (bytes < 0 || bytes > (b.size()+7)/8) throw new IOException("Neplatná ochrana pozemků.");
                byte[] data = new byte[bytes]; in.readFully(data); s.protectedLand.or(BitSet.valueOf(data));
                if (s.protectedLand.length() > b.size()) throw new IOException("Ochrana mimo průzkum.");
            }
            if(version>=3) {
                if(in.readInt()!=b.size())throw new IOException("Neplatný rozsah dopravních poznámek.");
                in.readFully(s.roadDirections);
                for(byte direction:s.roadDirections)if(direction<0||direction>4)throw new IOException("Neplatný směr dopravy.");
            }
            if (in.read() != -1) throw new IOException("Neočekávaná data za průzkumem.");
            return s;
        }
    }
    public Path exportMissing(Survey survey) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve("missing-" + survey.createdAt + ".csv");
        StringBuilder text = new StringBuilder("chunk_x,chunk_z,min_block_x,min_block_z\n");
        for (var c : survey.missing) text.append(c.x()).append(',').append(c.z()).append(',').append(c.x() * 16).append(',').append(c.z() * 16).append('\n');
        Files.writeString(target, text); return target;
    }
    public Path exportProposal(Survey survey,CityProposal.Preview preview)throws IOException{
        Files.createDirectories(directory);var p=preview.proposal();var impact=preview.impact();
        StringBuilder text=new StringBuilder("# ").append(Texts.label(p.solution().label)).append("\n\n");
        text.append("Problém: ").append(Texts.label(p.problem().label)).append("\n\nDůvod: ").append(p.reason()).append("\n\n");
        for(String change:p.changes())text.append("- ").append(change).append('\n');
        text.append("\nDopad: ").append(impact.cells()).append(" buněk, změna povrchu/režimu ").append(impact.changedSurface())
                .append(", budovy ").append(impact.buildings()).append(", les ").append(impact.forest()).append(", voda ").append(impact.water())
                .append(", ochrany ").append(impact.protectedCells()).append(", neznámé ").append(impact.unknown()).append(", mimo mapu ").append(impact.outside()).append(".\n\n")
                .append("Odhad zemních úprav: ").append(impact.earthwork()).append(" bloků³.\n\n").append(preview.limitation()).append("\n\n")
                .append("Pouze návrh. Export neprovádí změny světa a není souhlasem s demolicí.\n\n")
                .append("| X | Z | Před | Po | Směr před | Směr po | Y po |\n|---|---|---|---|---|---|---|\n");
        int count=0;for(var c:preview.changes()){
            if(count++>=1000){text.append("\nTabulka zkrácena na 1000 buněk; celkový dopad je uveden výše.\n");break;}
            text.append('|').append(survey.bounds.x(c.index())).append('|').append(survey.bounds.z(c.index())).append('|')
                    .append(Texts.label(survey.category(c.index()).label)).append('|').append(Texts.label(c.category().label)).append('|').append(survey.roadDirections[c.index()])
                    .append('|').append(c.direction()).append('|').append(c.y()).append("|\n");
        }
        Path target=directory.resolve("proposal-"+survey.createdAt+"-"+p.id()+".md");Files.writeString(target,text.toString());return target;
    }
}
