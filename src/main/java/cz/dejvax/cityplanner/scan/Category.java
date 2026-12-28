package cz.dejvax.cityplanner.scan;

public enum Category {
    UNKNOWN("cityplanner.legacy.254", 0xFF293342),
    EMPTY("cityplanner.legacy.255", 0xFF151D28),
    ROAD("cityplanner.legacy.256", 0xFF6D7C94),
    SIDEWALK("cityplanner.legacy.257", 0xFFBDC5D2),
    BUILDING("cityplanner.legacy.258", 0xFFE9AC79),
    PARKING("cityplanner.legacy.259", 0xFFB098D5),
    FARMLAND("cityplanner.legacy.260", 0xFFD6C16B),
    FOREST("cityplanner.legacy.261", 0xFF429772),
    WATER("cityplanner.legacy.262", 0xFF509FD6),
    HILL("cityplanner.legacy.263", 0xFF9B9A6B),
    VALLEY("cityplanner.legacy.264", 0xFF698F93),
    LAND("cityplanner.legacy.265", 0xFF85B69A),
    SIGN("cityplanner.legacy.266", 0xFFF57978),
    OTHER("cityplanner.legacy.267", 0xFF777D85),
    // Append only: survey v1/v2/v3 store category ordinals.
    DRIVEWAY("cityplanner.analysis.driveway", 0xFF8A8992),
    FENCE("cityplanner.analysis.fence", 0xFFAD8766);

    public final String label;
    public final int color;
    private static final Category[] INDEX = values();
    public static Category byId(int id) { return INDEX[id]; }
    Category(String label, int color) { this.label = label; this.color = color; }
}
