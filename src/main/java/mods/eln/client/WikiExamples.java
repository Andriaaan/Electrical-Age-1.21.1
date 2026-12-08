package mods.eln.client;

import mods.eln.Eln;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static mods.eln.i18n.I18N.tr;

/**
 * The wiki's example circuits: a diagram on a grid, numbered steps and the parts. The setups follow what the GameTests
 * build and check (OilCases, Wp9aCases, Wp10bCases, FuelLogisticsCases...). Built when the wiki opens, so the texts are
 * in the current language.
 */
public final class WikiExamples {
    private WikiExamples() {
    }

    /** A line on the diagram: its colour, its thickness and the item it is laid with. */
    public record Wire(int colour, int width, ItemStack item) {
    }

    /** A device on the diagram; accepts: the wire characters that join it. */
    public record Dev(ItemStack item, String accepts) {
    }

    /** unresolved: the names of parts no item was found for (the GameTest wants none). */
    public record Example(String title, ItemStack icon, String view, String[] grid, Map<Character, Dev> devs, String[] steps,
                   List<ItemStack> parts, List<String> unresolved) {
        /** The wires the grid uses, in legend order. */
        public List<Character> wiresUsed() {
            List<Character> out = new ArrayList<>();
            for (char c : WIRES.keySet())
                for (String row : grid) if (row.indexOf(c) >= 0 && !out.contains(c)) out.add(c);
            return out;
        }
    }

    public static final Map<Character, Wire> WIRES = new LinkedHashMap<>();

    static ItemStack item(String name) {
        if (name.startsWith("minecraft:") || name.startsWith("eln:"))
            return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(name)));
        return Eln.findItemStack(name);
    }

    private static final class B {
        final String title;
        final ItemStack icon;
        String view;
        String[] grid;
        final Map<Character, Dev> devs = new LinkedHashMap<>();
        String[] steps;
        final List<ItemStack> extra = new ArrayList<>();
        final List<String> unresolved = new ArrayList<>();

        B(String title, String icon) {
            this.title = title;
            this.icon = item(icon);
        }

        B grid(String view, String... rows) {
            this.view = view;
            this.grid = rows;
            return this;
        }

        B dev(char c, String name, String accepts) {
            devs.put(c, new Dev(item(name), accepts));
            return this;
        }

        B steps(String... s) {
            steps = s;
            return this;
        }

        B parts(String... names) {
            for (String n : names) {
                ItemStack s = item(n);
                if (s.isEmpty()) unresolved.add(n);
                extra.add(s);
            }
            return this;
        }

        Example build() {
            List<ItemStack> parts = new ArrayList<>();
            for (Dev d : devs.values()) add(parts, d.item);
            for (String row : grid)
                for (char c : row.toCharArray()) if (WIRES.containsKey(c)) add(parts, WIRES.get(c).item);
            for (ItemStack s : extra) add(parts, s);
            return new Example(title, icon, view, grid, devs, steps, parts, unresolved);
        }

        private static void add(List<ItemStack> parts, ItemStack s) {
            if (s.isEmpty()) return;
            for (ItemStack p : parts) if (ItemStack.isSameItem(p, s)) return;
            parts.add(s);
        }
    }

    public static List<Example> all() {
        if (WIRES.isEmpty()) {
            WIRES.put('=', new Wire(0xFFB4B9C0, 4, item("Low Voltage Cable")));
            WIRES.put('#', new Wire(0xFFE0883A, 4, item("Medium Voltage Cable")));
            WIRES.put('~', new Wire(0xFF62C462, 2, item("Signal Cable")));
            WIRES.put('w', new Wire(0xFF4C7FE8, 5, item("eln:pipe_kit_iron")));
            WIRES.put('f', new Wire(0xFFD8A23A, 5, item("eln:fuel_pipe")));
        }
        String top = tr("Seen from above"), side = tr("Seen from the side");
        List<Example> l = new ArrayList<>();

        l.add(new B(tr("First light"), "50V Incandescent Light Bulb")
            .grid(top, "gB=S=L")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('S', "Low Voltage Switch", "=")
            .dev('L', "Lamp Socket A", "=")
            .steps(tr("Place a Cost Oriented Battery: a new one is half charged."),
                tr("A battery has its plus on one side and its minus on the opposite side (the multimeter shows which). "
                    + "Lamps and machines return their current through the ground by themselves; a battery's minus must be "
                    + "joined to it: put a Ground Cable against the minus."),
                tr("From the plus, lay Low Voltage Cable to a Low Voltage Switch and on to a Lamp Socket A."),
                tr("Right-click the socket and put a 50V Incandescent Light Bulb in it."),
                tr("Right-click the switch with an empty hand: the lamp lights. Bulbs wear out, and the battery runs down: "
                    + "charge it as in the next example."))
            .parts("50V Incandescent Light Bulb", "MultiMeter").build());

        l.add(new B(tr("Solar panel charging a battery"), "Small Solar Panel")
            .grid(top, "gP===Bg")
            .dev('g', "Ground Cable", "").dev('P', "Small Solar Panel", "=").dev('B', "Cost Oriented Battery", "=")
            .steps(tr("Place a Small Solar Panel under the open sky, and a battery a few blocks away."),
                tr("Like the battery, the panel has a plus and a minus side: ground both minuses with Ground Cable and join "
                    + "the two plus sides with Low Voltage Cable."),
                tr("By day the panel gives up to about 59 V and charges the battery; at night it gives nothing. Hang your "
                    + "lamps and machines on the battery's line, as in First light."))
            .build());

        l.add(new B(tr("Powering a machine"), "50V Macerator")
            .grid(top, "gB=F=M")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('F', "Electrical Fuse Holder", "=")
            .dev('M', "50V Macerator", "=")
            .steps(tr("Feed the machine from a 50 V source: a battery (grounded as in First light), a generator or a "
                    + "turbine."),
                tr("Put an Electrical Fuse Holder in the line and right-click it with a Lead Fuse for low voltage cables: "
                    + "a fuse dies so your machines don't."),
                tr("Join the cable to any side of the 50V Macerator. Right-click it and put ore in: it grinds it into dust "
                    + "(its wiki page lists what it takes)."),
                tr("50 V machines want 50 V. A 200 V machine needs 200 V: see Stepping up to 200 V."))
            .parts("Lead Fuse for low voltage cables").build());

        l.add(new B(tr("Stepping up to 200 V"), "DC-DC Converter")
            .grid(top, "gB=D#M")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('D', "DC-DC Converter", "=#")
            .dev('M', "200V Macerator", "#")
            .steps(tr("Place a DC-DC Converter and fill it before you connect the power: a ferromagnetic core, and in "
                    + "each side's slot the cable that side runs on."),
                tr("The cable counts are the windings, and the ratio is secondary / primary: 1 Low Voltage Cable as the "
                    + "primary and 4 Medium Voltage Cable as the secondary turn 50 V into 200 V."),
                tr("Join the 50 V line to the primary side and run Medium Voltage Cable from the secondary side to your "
                    + "200 V machines."),
                tr("Use the cable made for the voltage: Low Voltage Cable on 200 V overheats and burns."))
            .parts("Cheap Ferromagnetic Core").build());

        l.add(new B(tr("Steam power plant"), "50V Steam Turbine")
            .grid(side, "Pwww", "  HB", "   T==L")
            .dev('P', "50V Oil Pump", "w").dev('H', "Stone Heat Furnace", "").dev('B', "Boiler", "w")
            .dev('T', "50V Steam Turbine", "=").dev('L', "Lamp Socket A", "=")
            .steps(tr("Put a 50V Steam Turbine on the ground and a Boiler on top of it: the steam goes straight down "
                    + "into the turbine."),
                tr("Set a Stone Heat Furnace with its back against a side of the boiler. Put coal in it; in its window, "
                    + "turn on taking fuel and set the temperature."),
                tr("Fill the boiler with water: water buckets by hand, or an iron pipe into the boiler's top from a 50V "
                    + "Oil Pump standing on Well Casing over water."),
                tr("The turbine's electricity comes out of its front and back: run Low Voltage Cable from there to your "
                    + "lamps and machines."),
                tr("Fit a Pipe Safety Valve on the boiler's pipe: a safety valve beats a burst."))
            .parts("minecraft:coal", "minecraft:water_bucket", "eln:well_casing", "eln:pipe_safety_valve").build());

        l.add(new B(tr("Light that turns on at night"), "Electrical Daylight Sensor")
            .grid(top, "  Y~N", "    ~", "gB==R==L")
            .dev('Y', "Electrical Daylight Sensor", "~").dev('N', "NOT Chip", "~").dev('g', "Ground Cable", "")
            .dev('B', "Cost Oriented Battery", "=").dev('R', "Low Voltage Relay", "=~").dev('L', "Lamp Socket A", "=")
            .steps(tr("Wire a lamp as in First light, but through a Low Voltage Relay instead of the switch."),
                tr("Place an Electrical Daylight Sensor where it sees the sky: its output is high by day."),
                tr("Run Signal Cable from the sensor through a NOT Chip to the relay's control side (its front). At "
                    + "night the chip's output is high and the relay closes: the lamp lights."))
            .parts("50V Incandescent Light Bulb").build());

        l.add(new B(tr("Generator on gasoline"), "50V Fuel Generator")
            .grid(top, "KfG==L")
            .dev('K', "eln:fuel_barrel", "f").dev('G', "50V Fuel Generator", "f=").dev('L', "Lamp Socket A", "=")
            .steps(tr("Fill a 50V Fuel Generator with gasoline: a bucket, or a fuel pipe from a fuel barrel (right-click "
                    + "the pipe's side at the barrel with an empty hand until it extracts)."),
                tr("Right-click the generator to start it: it gives about 52 V while it has fuel."),
                tr("Run Low Voltage Cable to your lamps and machines. It burns gasoline-type fuels only."))
            .parts("eln:gasoline_bucket").build());

        l.add(new B(tr("From oil to gasoline"), "Fractionating Column Base")
            .grid(top, "gB==O", "   =f", "   HCfK")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('O', "50V Oil Pump", "=f")
            .dev('H', "50V Electric Heater", "=").dev('C', "Fractionating Column Base", "f").dev('K', "eln:fuel_barrel", "f")
            .steps(tr("Put a 50V Oil Pump over an oil lake, with a column of Well Casing under it down to the oil."),
                tr("Power the pump with 50 V on any side: it fills its tank with crude."),
                tr("A fuel pipe from the pump (its side at the pump set to extract) carries the crude to a Fractionating "
                    + "Column Base. Stack Fractionating Column Segments on the base: with 4 you get every cut."),
                tr("Heat the base: a 50V Electric Heater with its back against it (power on the heater's sides), or a heat "
                    + "furnace. It distils above 350 °C."),
                tr("The cuts collect in the segments: gas at the top, then gasoline, diesel and heavy oil; the residue "
                    + "stays in the base. Draw each off with a fuel pipe into fuel barrels or a storage tank."))
            .parts("eln:well_casing", "Fractionating Column Segment", "eln:storage_tank").build());

        l.add(new B(tr("Wind turbine"), "Wind Turbine")
            .grid(top, "W===Bg")
            .dev('W', "Wind Turbine", "=").dev('B', "Cost Oriented Battery", "=").dev('g', "Ground Cable", "")
            .steps(tr("Put a Wind Turbine where the air around it is open: blocks near its blades take power away. The "
                    + "wind grows with height up to y 100 (none below y 0), and rain and storms add to it."),
                tr("It has one connection side, on the ground: run Low Voltage Cable from it to the plus of a battery "
                    + "(the battery's minus grounded, as in First light)."),
                tr("It gives up to about 59 V and 160 W in a good wind, day and night; the battery evens out the "
                    + "calm spells."))
            .build());

        l.add(new B(tr("Electric oven"), "Electrical Furnace")
            .grid(top, "gB==E")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('E', "Electrical Furnace", "=")
            .steps(tr("Put a heating element in the Electrical Furnace's slot: a Small 50V Copper Heating Corp for 50 V."),
                tr("The furnace takes its power on its back only: bring the Low Voltage Cable there."),
                tr("Put in what you want to smelt. In its window set the target temperature; with auto stop on, the "
                    + "heater turns off when nothing is left to smelt."))
            .parts("Small 50V Copper Heating Corp").build());

        l.add(new B(tr("Charging portable tools"), "50V Battery Charger")
            .grid(top, "gB==C")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('C', "50V Battery Charger", "=")
            .steps(tr("Place a 50V Battery Charger (on a floor or a wall) and bring 50 V to its front side."),
                tr("Put portable batteries, flashlights, drills or scanners in its slots."),
                tr("In its window, switch it to Charging. It draws up to its nominal power until they are full."))
            .parts("Portable Battery", "Small Flashlight").build());

        l.add(new B(tr("Stair light on a timer"), "Electrical Timer")
            .grid(top, "  K~T~", "     ~", "gB===R=L")
            .dev('K', "Signal Button", "~").dev('T', "Electrical Timer", "~").dev('g', "Ground Cable", "")
            .dev('B', "Cost Oriented Battery", "=").dev('R', "Low Voltage Relay", "=~").dev('L', "Lamp Socket A", "=")
            .steps(tr("Wire a lamp through a Low Voltage Relay, as in Light that turns on at night."),
                tr("Run Signal Cable from a Signal Button to the input of an Electrical Timer (its front), and from the "
                    + "timer's output (its back) to the relay's control side."),
                tr("Press the button: the timer holds its output high for the time set in its window, the relay closes "
                    + "and the lamp lights; pressing again starts the time over."))
            .parts("50V Incandescent Light Bulb").build());

        l.add(new B(tr("Protecting a line with a breaker"), "Electrical Breaker")
            .grid(top, "gB=K=M")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=").dev('K', "Electrical Breaker", "=")
            .dev('M', "50V Macerator", "=")
            .steps(tr("Put an Electrical Breaker in the line and a Low Voltage Cable in its slot: the cable sets the "
                    + "current it allows."),
                tr("In its window set the maximum (and minimum) voltage, then switch it on."),
                tr("It opens when the voltage leaves that range or the current exceeds the cable's limit, and unlike a "
                    + "fuse it is reset with the switch."))
            .build());

        l.add(new B(tr("Powering other mods' machines"), "50V Electrical Age to other energy exporter")
            .grid(top, "gB==X")
            .dev('g', "Ground Cable", "").dev('B', "Cost Oriented Battery", "=")
            .dev('X', "50V Electrical Age to other energy exporter", "=")
            .steps(tr("Bring 50 V to the front of a 50V Electrical Age to other energy exporter."),
                tr("Its back gives Forge Energy (FE): put the other mod's machine or energy cable against it."),
                tr("In its window, limit the power it takes, so it doesn't drain your batteries. 200 V and 800 V "
                    + "versions take more power."))
            .build());
        return l;
    }
}
