package cz.dejvax.cityplanner.scan;

public enum Category {
    UNKNOWN("Neprozkoumáno", 0xFF293342),
    EMPTY("Bez povrchu v rozsahu", 0xFF151D28),
    ROAD("Silnice?", 0xFF6D7C94),
    SIDEWALK("Chodník?", 0xFFBDC5D2),
    BUILDING("Budova / půdorys?", 0xFFE9AC79),
    PARKING("Parkoviště?", 0xFFB098D5),
    FARMLAND("Zemědělská plocha", 0xFFD6C16B),
    FOREST("Stromy / les", 0xFF429772),
    WATER("Řeka / jezero", 0xFF509FD6),
    HILL("Kopec?", 0xFF9B9A6B),
    VALLEY("Údolí?", 0xFF698F93),
    LAND("Volný pozemek?", 0xFF85B69A),
    SIGN("Dopravní značka", 0xFFF57978),
    OTHER("Ostatní / neurčeno", 0xFF777D85);

    public final String label;
    public final int color;
    private static final Category[] INDEX = values();
    public static Category byId(int id) { return INDEX[id]; }
    Category(String label, int color) { this.label = label; this.color = color; }
}
