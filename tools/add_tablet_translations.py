from pathlib import Path
import json

translations = {
    "tablet.title": ("Tablet městského plánování", "City Planning Tablet"),
    "tablet.readonly": ("Plánování pouze pro čtení · žádné stavění ani demolice", "Read-only planning · no construction or demolition"),
    "tablet.scan": ("Nový průzkum / oblast", "New survey / area"),
    "tablet.surveys": ("Uložené průzkumy", "Saved surveys"),
    "tablet.map": ("Interaktivní mapa", "Interactive map"),
    "tablet.roads": ("Nové silnice / alternativy", "New roads / alternatives"),
    "tablet.reconstruction": ("Rekonstrukce města", "City reconstruction"),
    "tablet.approved": ("Schválené návrhy / JSON", "Approved plans / JSON"),
    "tablet.palette": ("Palety bloků", "Block palettes"),
    "tablet.updates": ("Aktualizace", "Updates"),
    "tablet.close": ("Zavřít tablet", "Close tablet"),
    "tablet.menu": ("Tablet / hlavní menu", "Tablet / main menu"),
    "tablet.mode.client": ("Klientský režim: M otevře tablet bez registrace itemů.", "Client mode: M opens the tablet without registering items."),
    "tablet.mode.shared": ("Doplněk tabletu: skutečný item vyžaduje doplněk i na serveru.", "Tablet add-on: the real item requires the add-on on the server too."),
    "approved.title": ("Historie schválených návrhů", "Approved planning history"),
    "approved.help": ("Klikni pro JSON export. Schválení není povolení k demolici.", "Click to export JSON. Approval does not authorize demolition."),
    "approve": ("Schválit / JSON", "Approve / JSON"),
    "clear_via": ("Smazat Via", "Clear Via"),
    "material": ("Materiálový profil pro export (registry ID, volitelné)", "Export material profile (registry ID, optional)"),
    "palette.title": ("Konfigurovatelné palety bloků", "Configurable block palettes"),
    "palette.reload": ("Načíst palety ze souboru", "Reload palettes from file"),
    "palette.help": ("Uprav přesná registry ID v JSON. Změny platí pro další sken.", "Edit exact registry IDs in JSON. Changes apply to the next scan."),
    "layer.roads": ("Silnice", "Roads"),
    "layer.buildings": ("Budovy", "Buildings"),
    "layer.water": ("Voda", "Water"),
    "layer.vegetation": ("Vegetace", "Vegetation"),
    "layer.terrain": ("Terén", "Terrain"),
    "layer.sidewalks": ("Chodníky", "Sidewalks"),
    "layer.signs": ("Značky", "Signs"),
    "palette.block": ("Přesné registry ID bloku", "Exact block registry ID"),
    "palette.toggle": ("Přidat / odebrat ID", "Add / remove ID"),
}
root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/dejvax_city_planner/lang"
for index, locale in enumerate(("cs_cz", "en_us")):
    path = root / f"{locale}.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    data.update({"cityplanner." + key: pair[index] for key, pair in translations.items()})
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
