package mods.eln.wiki;

import mods.eln.misc.Utils;
import mods.eln.sim.PhysicalConstant;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

/**
 * A machine's mini-guide on its wiki page (WikiInfo lines): a "Data" table, then "Connection" and "How it works"
 * notes. Lines starting with {@link #HEAD} are drawn as headings, the rest as bullets. Values come from the
 * descriptor's own fields, so the guide follows the balance.
 */
public final class Guide {
    /** Marks a heading line (WikiScreen strips it). */
    public static final String HEAD = "#";
    /** A watchdog's voltage limit: setUNominal and setUMaxMin trip above 1.3 x nominal. */
    public static final double U_TRIP = 1.3;

    private final List<String> out;

    public Guide(List<String> out) {
        this.out = out;
    }

    public Guide data() {
        out.add(HEAD + tr("Data"));
        return this;
    }

    public Guide connection() {
        out.add(HEAD + tr("Connection"));
        return this;
    }

    public Guide works() {
        out.add(HEAD + tr("How it works"));
        return this;
    }

    public Guide row(String label, String value) {
        out.add("• " + label + ": " + value.trim());
        return this;
    }

    public Guide text(String line) {
        out.add("• " + line);
        return this;
    }

    public Guide voltage(double u) {
        return row(tr("Nominal voltage"), Utils.plotVolt(u));
    }

    public Guide power(double p) {
        return row(tr("Nominal power"), Utils.plotPower(p));
    }

    /** A signal part's voltage range, 0 .. SVU. */
    public Guide signal() {
        return row(tr("Signal range"), "0 – " + Utils.plotVolt(mods.eln.Eln.SVU).trim());
    }

    /** The logic levels every signal input reads (LogicFunction: low at or below 0.2 SVU, high at or above 0.6 SVU). */
    public Guide logicLevels() {
        return row(tr("Logic levels"), tr("low up to %1$, high from %2$", Utils.plotVolt(mods.eln.Eln.SVU * 0.2).trim(),
            Utils.plotVolt(mods.eln.Eln.SVU * 0.6).trim()));
    }

    /** How a six-node part's sides are named in its guide: as the player places it. */
    public Guide sides() {
        return text(tr("Sides are named as you place the part: far (away from you), near (towards you), left and right; on a wall, far is the top and near the bottom."));
    }

    public static String far() {
        return tr("the far side");
    }

    public static String near() {
        return tr("the near side");
    }

    /** The watchdog's trip voltage for a nominal u. */
    public Guide burnsOut(double u) {
        return row(tr("Burns out above"), Utils.plotVolt(u * U_TRIP));
    }

    /** A thermal limit in EA's thermal units (kelvin over the ambient), shown in °C. */
    public Guide overheats(double tcOverAmbient) {
        return row(tr("Breaks above"), tc(tcOverAmbient));
    }

    /** A temperature in EA's thermal units (kelvin over the ambient), in °C. */
    public static String tc(double tcOverAmbient) {
        return celsius(tcOverAmbient + PhysicalConstant.Tamb);
    }

    public static String celsius(double c) {
        return String.format("%.0f °C", c);
    }

    public static String mb(double v) {
        return String.format("%.0f mB", v);
    }

    public static String mbs(double v) {
        return String.format("%.0f mB/s", v);
    }
}
