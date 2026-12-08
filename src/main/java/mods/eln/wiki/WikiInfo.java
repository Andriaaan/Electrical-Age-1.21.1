package mods.eln.wiki;

import java.util.List;

/** A descriptor's own lines on its wiki page (1.12 ItemDefault.IPlugIn), translated, under its description. */
public interface WikiInfo {
    void wikiLines(List<String> lines);
}
