# Heritage trees for supporters

Vampire supporters can come with a predefined heritage. A player turned by one of these NPCs joins that heritage below the NPC instead of starting a new one.

The trees live in [heritages.json](../projects/vampirism/src/main/resources/heritages.json). NPCs are placed by the `player` name from [supporters.json](../projects/vampirism/src/main/resources/supporters.json). IntelliJ checks the file against [heritages.schema.json](../schemas/heritages.schema.json) and shows a short description for every field.

A line in the tree means "turned by", not family. Partners, siblings and so on only exist in the lore and the names.

## The file

`heritages.json` is a list of trees:

```json
[
  {
    "id": "house_morvaine",
    "name": "House Morvaine",
    "members": [ ... ]
  }
]
```

- `id` is stored in saved worlds, so don't change it once released.
- `name` is optional, see [Heading](#heading).
- Every member id can only be used in one heritage.

If a supporter is renamed or removed and the tree isn't updated, the NPC shows up as a `?` with its old player name, and the log has a warning. Run [heritage-overview.py](../scripts/heritage-overview.py) after changing either file, it lists such members at the end.

## Members

Every entry in `members` is one person in the tree:
- `id`: the `player` name of a supporter to place that NPC. Anyone else gets their own id. Prefix those per tree (`morvaine_`, `court_`, ...), so they never clash with a supporter added later.
- `name`: the name shown in the tree. Needed for everyone except supporters, who always use their supporter name.
- `parent`: id of the member who turned this one. Members without a parent are at the top.
- `lost_history`: draws the torn "lost history" band below this member, see below.
- `face`: a face for members that aren't supporters, see below.

Siblings are sorted alphabetically in the screen, the order in the file doesn't matter.

## Lost history

`lost_history` on a member draws the band between that member and the ones they turned. The Mother uses it: we know her, but not what happened between her and Martha.

```json
{ "id": "lore_mother", "name": "{The Mother}", "lost_history": true },
{ "id": "lore_martha", "name": "Martha", "parent": "lore_mother" }
```

If nobody knows where a tree starts, use a member without a name as the top. It only shows the band, with nothing above it:

```json
{ "id": "morvaine_origin", "lost_history": true },
{ "id": "morvaine_ilvana", "name": "Ilvana Morvaine", "parent": "morvaine_origin" }
```

This only works at the very top. Everyone else needs a name.

## Ink and corruption

Parts of a name can be hidden or corrupted:
- `[...]` is covered by an ink blot. The text under it can't be seen in game, but it decides the width and shape of the blot. `"[Aldous], brother of Martha"`
- `{...}` gets zalgo-like marks above and below every letter, which flicker every now and then. `"{The Mother}"`

Both also work for single letters (`"Sev[er]ian"`) and in the heritage `name`. They can't be nested and have to be closed. Supporter names are never touched, even if they contain brackets.

## Faces

Members that aren't supporters show a `?` unless they have a `face`:

```json
{ "id": "morvaine_ilvana", "name": "Ilvana Morvaine", "face": "morvaine_ilvana" }
```

This uses `assets/vampirism/textures/gui/sprites/heritage/face/morvaine_ilvana.png`, an 8x8 image of the front of the head with the hat layer merged in. Subfolders work too (`"face": "morvaine/ilvana"`). Name the file after the member id, so it's clear where it's used. A typo shows the missing texture. Supporters can't have a face, they use their skin.

## Heading

The heading of the heritage screen is
1. the heritage `name`, if there is one
2. otherwise "Heritage of ..." with the name of the top member, if there is only one. A nameless lost history with a single member below counts as that member.
3. otherwise just "Heritage"

"Heritage of ..." is translated, a heritage `name` is not. So if the automatic heading already fits, like "Heritage of {The Mother}", leave the `name` out.

## Mistakes

A tree with a mistake is skipped, and the log says which one and why: unknown parent, a cycle, an id used twice, a blank name, a name or face on a supporter, unclosed or nested brackets. The other trees still load, so start a world once after changing the file and check the log. A missing name is the exception, see [The file](#the-file).
