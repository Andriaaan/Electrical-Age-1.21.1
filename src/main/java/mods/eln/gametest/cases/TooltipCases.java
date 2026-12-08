package mods.eln.gametest.cases;

import mods.eln.generic.GenericItemBlockUsingDamageDescriptor;
import mods.eln.generic.GenericItemUsingDamageDescriptor;
import mods.eln.generic.IDescriptorItem;
import mods.eln.gametest.TestCase;
import mods.eln.gametest.TestContext;
import mods.eln.registry.ElnRegistry;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Item tooltips (client ItemTooltips, 26.x): every descriptor's 1.12 addInformation runs without a player (as for a
 * tooltip outside the world) without throwing, and the Scanner explains itself.
 */
public final class TooltipCases {
    private TooltipCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new TooltipCase());
        cases.add(new WikiExamplesCase());
        cases.add(new MachineGuidesCase());
    }

    /** Every machine (transparent node) has a wiki mini-guide with its data and connections, and no placeholder is left. */
    static final class MachineGuidesCase implements TestCase {
        public String name() {
            return "machine guides";
        }

        public String id() {
            return "wiki_machine_guides";
        }

        public int width() {
            return 1;
        }

        public void build(TestContext ctx) {
        }

        public void measure(TestContext ctx) {
            List<String> bad = new ArrayList<>();
            int n = 0;
            for (var e : mods.eln.Eln.transparentNodeItem.all().entrySet()) {
                var d = e.getValue();
                if (mods.eln.Eln.transparentNodeItem.isHidden(e.getKey()) || d instanceof mods.eln.gridnode.GridDescriptor) continue;
                if (!(d instanceof mods.eln.wiki.WikiInfo w)) {
                    bad.add(d.name + ": no guide");
                    continue;
                }
                List<String> lines = new ArrayList<>();
                w.wikiLines(lines);
                n++;
                if (!lines.contains(mods.eln.wiki.Guide.HEAD + "Data") || !lines.contains(mods.eln.wiki.Guide.HEAD + "Connection"))
                    bad.add(d.name + ": no data or connection");
                for (String l : lines) if (l.matches(".*%\\d\\$.*")) bad.add(d.name + ": placeholder in " + l);
            }
            ctx.check("wiki machine guides: " + n + " machines, each with data and connections", bad.isEmpty() && n > 40,
                String.join("; ", bad));
            // lamps, lamp sockets and supplies, relays and cables (six-node parts and the lamp items)
            List<Object> parts = new ArrayList<>();
            for (var e : mods.eln.Eln.sixNodeItem.all().entrySet())
                if (!mods.eln.Eln.sixNodeItem.isHidden(e.getKey())) parts.add(e.getValue());
            for (var e : mods.eln.Eln.sharedItem.all().entrySet())
                if (!mods.eln.Eln.sharedItem.isHidden(e.getKey())) parts.add(e.getValue());
            List<String> badParts = new ArrayList<>();
            int m = 0;
            for (Object d : parts) {
                boolean wanted = d instanceof mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
                    || d instanceof mods.eln.sixnode.thermalcable.ThermalCableDescriptor
                    || d instanceof mods.eln.sixnode.groundcable.GroundCableDescriptor
                    || d instanceof mods.eln.sixnode.electricalrelay.ElectricalRelayDescriptor
                    || d instanceof mods.eln.sixnode.lampsocket.LampSocketDescriptor
                    || d instanceof mods.eln.sixnode.lampsupply.LampSupplyDescriptor
                    || d instanceof mods.eln.sixnode.EmergencyLampDescriptor
                    || d instanceof mods.eln.item.LampDescriptor;
                if (!wanted) continue;
                String name = d instanceof mods.eln.generic.GenericItemBlockUsingDamageDescriptor g ? g.name
                    : ((mods.eln.generic.GenericItemUsingDamageDescriptor) d).name;
                if (!(d instanceof mods.eln.wiki.WikiInfo w)) {
                    badParts.add(name + ": no guide");
                    continue;
                }
                List<String> lines = new ArrayList<>();
                w.wikiLines(lines);
                m++;
                if (!lines.contains(mods.eln.wiki.Guide.HEAD + "Data") || !lines.contains(mods.eln.wiki.Guide.HEAD + "Connection"))
                    badParts.add(name + ": no data or connection");
                for (String l : lines) {
                    if (l.matches(".*%\\d\\$.*")) badParts.add(name + ": placeholder in " + l);
                    if (l.startsWith("• Lifetime: 0 h")) badParts.add(name + ": no lifetime");   // (1.12: config sharing only)
                }
            }
            ctx.check("wiki part guides: " + m + " lamps, relays and cables, each with data and connections", badParts.isEmpty() && m > 20,
                String.join("; ", badParts));
        }
    }

    /** The wiki's example circuits name only items that exist: every icon, device and part resolves. */
    static final class WikiExamplesCase implements TestCase {
        public String name() {
            return "wiki examples";
        }

        public String id() {
            return "wiki_examples_resolve";
        }

        public int width() {
            return 1;
        }

        public void build(TestContext ctx) {
        }

        public void measure(TestContext ctx) {
            List<String> missing = new ArrayList<>();
            var all = mods.eln.client.WikiExamples.all();
            for (var e : all) {
                if (e.icon().isEmpty()) missing.add(e.title() + ": icon");
                for (String n : e.unresolved()) missing.add(e.title() + ": part " + n);
                for (var d : e.devs().entrySet()) if (d.getValue().item().isEmpty()) missing.add(e.title() + ": " + d.getKey());
                for (char c : e.wiresUsed()) if (mods.eln.client.WikiExamples.WIRES.get(c).item().isEmpty()) missing.add(e.title() + ": wire " + c);
                for (String row : e.grid())
                    for (char c : row.toCharArray())
                        if (c != ' ' && !e.devs().containsKey(c) && !mods.eln.client.WikiExamples.WIRES.containsKey(c))
                            missing.add(e.title() + ": unknown cell " + c);
            }
            ctx.check("wiki examples: " + all.size() + " examples, every item found", missing.isEmpty() && all.size() == 14,
                String.join("; ", missing));
        }
    }

    static final class TooltipCase implements TestCase {
        public String name() {
            return "item tooltips";
        }

        public int width() {
            return 1;
        }

        public void build(TestContext ctx) {
        }

        static List<String> lines(ItemStack stack) {
            List<String> l = new ArrayList<>();
            Object d = ((IDescriptorItem) stack.getItem()).getEaDescriptor();
            if (d instanceof GenericItemUsingDamageDescriptor g) g.addInformation(stack, null, l, false);
            else if (d instanceof GenericItemBlockUsingDamageDescriptor b) b.addInformation(stack, null, l, false);
            return l;
        }

        public void measure(TestContext ctx) {
            List<String> failed = new ArrayList<>();
            int items = 0, withText = 0;
            for (var h : ElnRegistry.ALL_ITEMS) {
                if (!(h.get() instanceof IDescriptorItem)) continue;
                items++;
                ItemStack s = new ItemStack(h.get());
                try {
                    if (!lines(s).isEmpty()) withText++;
                } catch (RuntimeException e) {
                    failed.add(s.getHoverName().getString() + ": " + e);
                }
            }
            ctx.line(String.format("tooltips: %d of %d descriptor items have text", withText, items));
            ctx.check("tooltips: addInformation never throws", failed.isEmpty(), String.join("; ", failed));
            List<String> scanner = lines(mods.eln.Eln.findItemStack("Scanner", 1));
            ctx.check("tooltips: Scanner explains itself", scanner.size() >= 3, String.join(" | ", scanner));
        }
    }
}
