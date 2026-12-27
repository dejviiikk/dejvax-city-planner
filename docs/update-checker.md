# Update checker

Based on the web repository's `docs/api.md` schemaVersion 1 and Road Builder
0.4.1's working metadata checker, adapted to exact ID `dejvax_city_planner` and
repository `dejviiikk/dejvax-city-planner`.

Endpoint: <https://dejvax-city-building.dejvax.workers.dev/api/updates>

- Client-only asynchronous metadata request, 8-second request / 3-second connect
  timeout, maximum 1 MiB body, no redirects and no JAR download by the mod.
- Check schema first; match exact ID and repository. Use Fabric Loader semantic
  versions and `VersionPredicate` for Minecraft and loader compatibility.
- Accept client or universal environments, Fabric loader, BETA/RC/STABLE channels.
  ALPHA/unknown channels, incompatible releases and older/equal versions are excluded.
- Multiple predicate entries are OR; comparisons within each entry use Fabric's
  parser. Publication order and tag names are not used to select versions.
- One automatic request per client session after first joining a world, and at
  most one chat notification per session across reconnects and manual checks.
- Manual checks obey the same 15-minute minimum plus 0–60 seconds jitter. A
  failure is `unavailable`, never `up to date`, and cannot cause retry-on-join spam.
  There is no scheduled retry loop; another manual check is allowed after cooldown.
- Catalog schema, HTTP, transport and parse errors show an unavailable status.
  A malformed release does not hide another valid compatible release. A catalog
  containing only malformed entries for this mod fails instead of reporting current.
- Download update and Changelog use clickable `OPEN_URL` HTTPS links. The normal
  Minecraft link-confirmation setting still applies. Installation is always manual.
- Tablet → Updates can disable update notifications **and automatic checks**.
  Preference is stored in `config/dejvax-city-planner-updates.json`. Explicit
  manual checks remain possible after cooldown. No server setting is modified.
- CZ/EN translation keys cover UI, chat, unavailable/current states and opt-out.
- The optional item add-on does not run its own checker. It has a separate exact
  ID and should be upgraded with the main release according to release notes.

The endpoint was queried read-only during development and returned verified
City Planner 0.3.0-beta metadata. The checker correctly must not recommend it to
an installed 0.4.0-beta. Website onboarding/public catalog synchronization may
lag a GitHub release; a successful upload is not a guarantee of immediate API visibility.
