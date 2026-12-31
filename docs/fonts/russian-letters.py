"""Makes the Russian letter forms of Sofia Sans the default ones.

The font shows Bulgarian forms unless the text is marked as Russian (OpenType `locl`), and Compose does not do that
on every system. Usage: python3 russian-letters.py <original.ttf> <result.ttf> (needs fonttools).
"""
import sys

from fontTools.ttLib import TTFont

font = TTFont(sys.argv[1], recalcTimestamp=False)
gsub = font["GSUB"].table
forms = {}
for script in gsub.ScriptList.ScriptRecord:
    for language in script.Script.LangSysRecord:
        if (script.ScriptTag, language.LangSysTag.strip()) != ("cyrl", "RUS"):
            continue
        for index in language.LangSys.FeatureIndex:
            record = gsub.FeatureList.FeatureRecord[index]
            if record.FeatureTag != "locl":
                continue
            for lookup in record.Feature.LookupListIndex:
                for table in gsub.LookupList.Lookup[lookup].SubTable:
                    forms.update(getattr(table, "ExtSubTable", table).mapping)
if not forms:
    sys.exit("No Russian forms in this font")
changed = set()
for table in font["cmap"].tables:
    if not table.isUnicode():
        continue
    for code, glyph in table.cmap.items():
        if glyph in forms:
            table.cmap[code] = forms[glyph]
            changed.add(chr(code))
font.save(sys.argv[2])
print("Changed:", "".join(sorted(changed)))
