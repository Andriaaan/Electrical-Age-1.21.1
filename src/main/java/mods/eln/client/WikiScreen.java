package mods.eln.client;

import mods.eln.misc.Recipe;
import mods.eln.misc.RecipesList;
import mods.eln.misc.Utils;
import mods.eln.transparentnode.electricalmachine.ElectricalMachineDescriptor;
import mods.eln.wiki.Data;
import mods.eln.wiki.WikiInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static mods.eln.i18n.I18N.tr;

/**
 * EA's in-game wiki (1.12 wiki.Root, ItemDefault, Search), opened with the wiki key (X): the index lists EA's items by
 * group (wiki.Data; items in no group under "Other") with a search box; an item's page shows its description, its
 * crafting and smelting recipes, the EA machines that make or take it, and what it crafts. Clicking a stack opens its
 * page; Backspace, the right mouse button or the arrow go back. Above the groups, the example circuits (WikiExamples):
 * a diagram, numbered steps and the parts.
 */
public final class WikiScreen extends Screen {
    private static final int W = 264, SLOT = 18, MAX_USES = 30;
    private static final int BG = 0xF0181C22, EDGE = 0xFF5C6878, SLOT_BG = 0xFF2C323A, SLOT_EDGE = 0xFF0E1014;
    private static final int TITLE = 0xFFE8C060, HEAD = 0xFFF0D080, TEXT = 0xFFD8D8D8, DIM = 0xFF9AA0A8;

    private final Screen parent;
    private final Deque<Loc> history = new ArrayDeque<>();
    private ItemStack page = ItemStack.EMPTY;
    private WikiExamples.Example example;
    private List<WikiExamples.Example> examples = List.of();
    private String query = "";
    private EditBox search;
    private Button back;
    private int left, top, h, scroll, contentH;
    private final List<El> els = new ArrayList<>();

    /** Where the wiki is: the index (both empty), an item's page or an example's. */
    private record Loc(ItemStack item, WikiExamples.Example example) {
    }

    /**
     * At content coordinates: a label (text; link: an example it opens), a slot showing one of its stacks (cycling once a
     * second), or a diagram cell's wire (mask: up 1, right 2, down 4, left 8; colour, width).
     */
    private record El(int x, int y, FormattedCharSequence text, int colour, ItemStack[] stacks, Object link, int mask, int width) {
        El(int x, int y, FormattedCharSequence text, int colour, ItemStack[] stacks) {
            this(x, y, text, colour, stacks, null, 0, 0);
        }

        boolean isSlot() {
            return text == null && mask == 0;
        }

        ItemStack shown() {
            return stacks.length == 0 ? ItemStack.EMPTY : stacks[(int) (System.currentTimeMillis() / 1000 % stacks.length)];
        }
    }

    public WikiScreen(Screen parent, ItemStack open) {
        super(Component.literal(tr("Electrical Age wiki")));
        this.parent = parent;
        if (open != null && !open.isEmpty()) page = open.copyWithCount(1);
    }

    private int startExample = -1;

    /** The wiki open at its i-th example (the visual check). */
    static WikiScreen atExample(int i) {
        WikiScreen w = new WikiScreen(null, null);
        w.startExample = i;
        return w;
    }

    private int startScroll;

    /** The wiki open at an item's page, scrolled down by `scroll` pixels (the visual check). */
    static WikiScreen scrolled(ItemStack page, int scroll) {
        WikiScreen w = new WikiScreen(null, page);
        w.startScroll = scroll;
        return w;
    }

    private boolean atIndex() {
        return page.isEmpty() && example == null;
    }

    @Override
    protected void init() {
        h = Math.min(232, height - 16);
        left = (width - W) / 2;
        top = (height - h) / 2;
        search = new EditBox(font, left + W - 110, top + 5, 102, 14, Component.literal(tr("Search")));
        search.setHint(Component.literal(tr("Search")).withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(query);
        examples = WikiExamples.all();
        if (startExample >= 0 && startExample < examples.size() && atIndex()) example = examples.get(startExample);
        startExample = -1;
        search.setResponder(s -> {
            query = s;
            scroll = 0;
            rebuild();
        });
        addRenderableWidget(search);
        back = addRenderableWidget(Button.builder(Component.literal("<"), b -> goBack()).bounds(left + 5, top + 4, 16, 16).build());
        scroll = startScroll;
        startScroll = 0;
        rebuild();
    }

    private int viewTop() {
        return top + 24;
    }

    private int viewBottom() {
        return top + h - 6;
    }

    private void open(ItemStack s) {
        if (s.isEmpty() || (!page.isEmpty() && ItemStack.isSameItem(s, page))) return;
        history.push(new Loc(page, example));
        page = s.copyWithCount(1);
        example = null;
        scroll = 0;
        rebuild();
    }

    private void open(WikiExamples.Example e) {
        history.push(new Loc(page, example));
        page = ItemStack.EMPTY;
        example = e;
        scroll = 0;
        rebuild();
    }

    private void goBack() {
        if (atIndex() && history.isEmpty()) return;
        Loc l = history.isEmpty() ? new Loc(ItemStack.EMPTY, null) : history.pop();
        page = l.item;
        example = l.example;
        scroll = 0;
        rebuild();
    }

    // ---- layout

    private void rebuild() {
        els.clear();
        boolean index = atIndex();
        search.visible = index;
        search.active = index;
        back.visible = !index || !history.isEmpty();
        contentH = index ? buildIndex() : example != null ? buildExample() : buildPage();
        scroll = Math.max(0, Math.min(scroll, contentH - (viewBottom() - viewTop())));
    }

    private void label(int x, int y, String s, int colour) {
        els.add(new El(x, y, Component.literal(s).getVisualOrderText(), colour, new ItemStack[0]));
    }

    private int wrapped(int x, int y, Component c, int colour) {
        for (FormattedCharSequence line : font.split(c, W - 16 - x)) {
            els.add(new El(x, y, line, colour, new ItemStack[0]));
            y += 10;
        }
        return y;
    }

    private void slot(int x, int y, ItemStack... stacks) {
        els.add(new El(x, y, null, 0, stacks));
    }

    private void slot(int x, int y, Ingredient ing) {
        slot(x, y, ing.isEmpty() ? new ItemStack[0] : ing.getItems());
    }

    /** The groups (or the search's matches) as rows of 13 stacks. */
    private int buildIndex() {
        Map<String, List<ItemStack>> groups = new LinkedHashMap<>();
        Set<Item> seen = new HashSet<>();
        for (var g : Data.groupes.entrySet()) {
            groups.put(tr(g.getKey()), new ArrayList<>(g.getValue()));
            for (ItemStack s : g.getValue()) seen.add(s.getItem());
        }
        List<ItemStack> other = new ArrayList<>();
        for (Item i : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("eln") && seen.add(i)) other.add(new ItemStack(i));
        }
        if (!other.isEmpty()) groups.put(tr("Other"), other);

        int y = 0;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty()) {
            List<ItemStack> hits = new ArrayList<>();
            for (List<ItemStack> l : groups.values())
                for (ItemStack s : l) if (s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) hits.add(s);
            List<WikiExamples.Example> ex = new ArrayList<>();
            for (var e : examples) if (e.title().toLowerCase(Locale.ROOT).contains(q)) ex.add(e);
            label(0, y, tr("Found: %1$", hits.size() + ex.size()), HEAD);
            y = exampleList(ex, y + 11);
            return grid(hits, y);
        }
        label(0, y, tr("Example circuits"), HEAD);
        y = exampleList(examples, y + 11) + 6;
        for (var g : groups.entrySet()) {
            label(0, y, g.getKey(), HEAD);
            y = grid(g.getValue(), y + 11) + 6;
        }
        return y;
    }

    /** One row per example: its icon and its title, both opening it. */
    private int exampleList(List<WikiExamples.Example> list, int y) {
        for (var e : list) {
            els.add(new El(0, y, null, 0, new ItemStack[]{e.icon()}, e, 0, 0));
            els.add(new El(SLOT + 6, y + 5, Component.literal(e.title()).withStyle(ChatFormatting.UNDERLINE).getVisualOrderText(),
                TEXT, new ItemStack[0], e, 0, 0));
            y += SLOT + 2;
        }
        return y;
    }

    /** An example: title, the diagram on its grid with a legend of its wires, the steps, the parts. */
    private int buildExample() {
        var e = example;
        slot(0, 0, e.icon());
        els.add(new El(SLOT + 4, 5, Component.literal(e.title()).getVisualOrderText(), TITLE, new ItemStack[0]));
        int y = SLOT + 6;
        label(0, y, e.view() + ":", DIM);
        y += 12;
        final int cell = 20;
        int cols = 0;
        for (String row : e.grid()) cols = Math.max(cols, row.length());
        int x0 = Math.max(0, (W - 16 - cols * cell) / 2);
        els.add(new El(x0 - 4, y - 4, null, 0, null, null, -1, cols * cell + 8 + ((e.grid().length * cell + 8) << 16)));
        for (int r = 0; r < e.grid().length; r++) {
            String row = e.grid()[r];
            for (int c = 0; c < row.length(); c++) {
                char ch = row.charAt(c);
                int x = x0 + c * cell, cy = y + r * cell;
                var dev = e.devs().get(ch);
                if (dev != null) {
                    slot(x + 1, cy + 1, dev.item());
                    continue;
                }
                var wire = WikiExamples.WIRES.get(ch);
                if (wire == null) continue;
                int mask = 0;
                int[][] d = {{0, -1, 1}, {1, 0, 2}, {0, 1, 4}, {-1, 0, 8}};
                for (int[] k : d) {
                    char n = cellAt(e.grid(), r + k[1], c + k[0]);
                    var nd = e.devs().get(n);
                    if (n == ch || (nd != null && nd.accepts().indexOf(ch) >= 0)) mask |= k[2];
                }
                els.add(new El(x, cy, null, wire.colour(), null, null, mask == 0 ? 16 : mask, wire.width()));
            }
        }
        y += e.grid().length * cell + 8;
        for (char ch : e.wiresUsed()) {
            var wire = WikiExamples.WIRES.get(ch);
            els.add(new El(0, y + 7, null, wire.colour(), null, null, 2 | 8, wire.width()));
            slot(cell + 2, y, wire.item());
            label(cell + SLOT + 6, y + 5, wire.item().getHoverName().getString(), TEXT);
            y += SLOT + 1;
        }
        y += 6;
        for (int i = 0; i < e.steps().length; i++) {
            y = wrapped(0, y, Component.literal((i + 1) + ". " + e.steps()[i]), TEXT) + 3;
        }
        y += 4;
        label(0, y, tr("Parts:"), HEAD);
        return grid(e.parts(), y + 11);
    }

    private static char cellAt(String[] grid, int r, int c) {
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[r].length()) return ' ';
        return grid[r].charAt(c);
    }

    private int grid(List<ItemStack> stacks, int y) {
        int perRow = (W - 16) / SLOT, i = 0;
        for (ItemStack s : stacks) slot((i % perRow) * SLOT, y + (i++ / perRow) * SLOT, s);
        return y + (stacks.size() + perRow - 1) / perRow * SLOT;
    }

    /** An item's page: what it is, how it is made, what it makes. */
    private int buildPage() {
        var mc = minecraft;
        slot(0, 0, page);
        els.add(new El(SLOT + 4, 5, page.getHoverName().getVisualOrderText(), TITLE, new ItemStack[0]));
        int y = SLOT + 6;
        List<Component> tip = page.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.Default.NORMAL);
        for (int i = 1; i < tip.size(); i++) {
            if (tip.get(i).getString().equals("Electrical Age")) continue;   // the mod's name, added under every tooltip
            y = wrapped(0, y, tip.get(i), TEXT);
        }
        Object desc = Utils.getItemObject(page);
        if (desc instanceof WikiInfo info) {
            List<String> lines = new ArrayList<>();
            info.wikiLines(lines);
            y += 4;
            for (String l : lines) {
                if (l.startsWith(mods.eln.wiki.Guide.HEAD)) {   // a mini-guide heading
                    y += 4;
                    label(0, y, l.substring(1), HEAD);
                    y += 11;
                } else y = wrapped(0, y, Component.literal(l), l.startsWith(" ") ? DIM : TEXT);
            }
        }
        y += 6;

        var recipes = mc.level.getRecipeManager();
        var access = mc.level.registryAccess();
        List<RecipeHolder<CraftingRecipe>> crafting = recipes.getAllRecipesFor(RecipeType.CRAFTING);

        // how it is made: crafting, then smelting and blasting, then EA's machines
        List<CraftingRecipe> makes = new ArrayList<>();
        for (var r : crafting) if (ItemStack.isSameItem(r.value().getResultItem(access), page)) makes.add(r.value());
        List<AbstractCookingRecipe> cooked = new ArrayList<>();
        for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING))
            for (var r : recipes.getAllRecipesFor(type))
                if (ItemStack.isSameItem(r.value().getResultItem(access), page)) cooked.add(r.value());
        List<Recipe> machineMakes = new ArrayList<>();
        List<List<ItemStack>> machineMakesBy = new ArrayList<>();
        for (RecipesList l : RecipesList.listOfList)
            for (Recipe r : l.getRecipeFromOutput(page)) {
                machineMakes.add(r);
                machineMakesBy.add(l.getMachines());
            }
        if (makes.isEmpty() && cooked.isEmpty() && machineMakes.isEmpty()) {
            label(0, y, tr("Cannot be crafted!"), DIM);
            y += 14;
        }
        if (!makes.isEmpty()) {
            label(0, y, tr("Recipe:"), HEAD);
            y = craftingGrids(makes, y + 11, access) + 4;
        }
        if (!cooked.isEmpty()) {
            label(0, y, tr("Smelting:"), HEAD);
            y += 11;
            for (var r : cooked) {
                slot(0, y, r.getIngredients().get(0));
                label(SLOT + 4, y + 5, "→", DIM);
                slot(SLOT + 14, y, new ItemStack(r.getType() == RecipeType.BLASTING ? Items.BLAST_FURNACE : Items.FURNACE));
                label(2 * SLOT + 18, y + 5, "→", DIM);
                slot(2 * SLOT + 28, y, r.getResultItem(access));
                y += SLOT + 2;
            }
            y += 4;
        }
        if (!machineMakes.isEmpty()) {
            label(0, y, tr("Created by:"), HEAD);
            y = machineRows(machineMakes, machineMakesBy, y + 11) + 4;
        }

        // what it is used for
        if (desc instanceof ElectricalMachineDescriptor m && !m.recipe.getRecipes().isEmpty()) {
            label(0, y, tr("Processes:"), HEAD);
            List<List<ItemStack>> none = new ArrayList<>();
            for (int i = 0; i < m.recipe.getRecipes().size(); i++) none.add(List.of());
            y = machineRows(m.recipe.getRecipes(), none, y + 11) + 4;
        }
        List<Recipe> machineUses = new ArrayList<>();
        List<List<ItemStack>> machineUsesBy = new ArrayList<>();
        for (RecipesList l : RecipesList.listOfList) {
            Recipe r = l.getRecipe(page.copyWithCount(64));
            if (r != null) {
                machineUses.add(r);
                machineUsesBy.add(l.getMachines());
            }
        }
        if (!machineUses.isEmpty()) {
            label(0, y, tr("Can create:"), HEAD);
            y = machineRows(machineUses, machineUsesBy, y + 11) + 4;
        }
        List<CraftingRecipe> uses = new ArrayList<>();
        for (var r : crafting) {
            for (Ingredient ing : r.value().getIngredients()) {
                if (!ing.isEmpty() && ing.test(page)) {
                    uses.add(r.value());
                    break;
                }
            }
        }
        if (uses.isEmpty()) {
            label(0, y, tr("Is not a crafting material!"), DIM);
            y += 14;
        } else {
            label(0, y, tr("Can be used to craft:"), HEAD);
            y = craftingGrids(uses.subList(0, Math.min(MAX_USES, uses.size())), y + 11, access);
            if (uses.size() > MAX_USES) {
                label(0, y, tr("...and %1$ more", uses.size() - MAX_USES), DIM);
                y += 12;
            }
        }
        return y;
    }

    /** 3x3 grids with their results, two to a row. */
    private int craftingGrids(List<CraftingRecipe> list, int y, net.minecraft.core.HolderLookup.Provider access) {
        int col = 0;
        for (CraftingRecipe r : list) {
            int x = col * 124;
            var ings = r.getIngredients();
            int w = r instanceof ShapedRecipe s ? s.getWidth() : 3;
            for (int gy = 0; gy < 3; gy++) {
                for (int gx = 0; gx < 3; gx++) {
                    int i = r instanceof ShapedRecipe s ? (gx < s.getWidth() && gy < s.getHeight() ? gy * w + gx : -1) : gy * 3 + gx;
                    if (i >= 0 && i < ings.size()) slot(x + gx * SLOT, y + gy * SLOT, ings.get(i));
                    else slot(x + gx * SLOT, y + gy * SLOT);
                }
            }
            label(x + 3 * SLOT + 5, y + SLOT + 5, r instanceof ShapedRecipe ? "→" : "⇢", DIM);
            slot(x + 3 * SLOT + 18, y + SLOT, r.getResultItem(access));
            if (++col == 2) {
                col = 0;
                y += 3 * SLOT + 6;
            }
        }
        return col == 0 ? y : y + 3 * SLOT + 6;
    }

    /** EA machine recipes, one to a row: input, machine, outputs, energy. */
    private int machineRows(List<Recipe> list, List<List<ItemStack>> machines, int y) {
        for (int k = 0; k < list.size(); k++) {
            Recipe r = list.get(k);
            int x = 0;
            slot(x, y, r.input);
            x += SLOT + 2;
            label(x, y + 5, "→", DIM);
            x += 10;
            List<ItemStack> by = machines.get(k);
            if (!by.isEmpty()) {
                slot(x, y, by.toArray(new ItemStack[0]));
                x += SLOT + 2;
                label(x, y + 5, "→", DIM);
                x += 10;
            }
            for (ItemStack out : r.maxOutput()) {
                slot(x, y, out);
                x += SLOT;
            }
            label(x + 6, y + 5, Utils.plotEnergy(r.energy), DIM);
            y += SLOT + 2;
        }
        return y;
    }

    // ---- drawing and input

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        g.fill(left - 1, top - 1, left + W + 1, top + h + 1, EDGE);
        g.fill(left, top, left + W, top + h, BG);
        g.fill(left + 4, viewTop() - 3, left + W - 4, viewTop() - 2, EDGE);
        int tx = back.visible ? left + 26 : left + 8;
        g.drawString(font, atIndex() ? tr("Electrical Age wiki") : tr("Wiki"), tx, top + 9, TITLE, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x0 = left + 8, y0 = viewTop() - scroll;
        g.enableScissor(left, viewTop(), left + W, viewBottom());
        ItemStack hover = ItemStack.EMPTY;
        for (El e : els) {
            int x = x0 + e.x, y = y0 + e.y;
            if (y > viewBottom() || y + (e.mask == -1 ? e.width >> 16 : SLOT) < viewTop()) continue;
            if (e.text != null) {
                g.drawString(font, e.text, x, y, e.colour, false);
                continue;
            }
            if (e.mask == -1) {   // the diagram's board
                int bw = e.width & 0xFFFF, bh = e.width >> 16;
                g.fill(x, y, x + bw, y + bh, 0xFF0F1216);
                for (int gx = x + 4; gx <= x + bw - 4; gx += 20) g.fill(gx, y + 4, gx + 1, y + bh - 4, 0xFF1C2128);
                for (int gy = y + 4; gy <= y + bh - 4; gy += 20) g.fill(x + 4, gy, x + bw - 4, gy + 1, 0xFF1C2128);
                continue;
            }
            if (e.mask > 0) {   // a wire through a diagram cell, from its centre to the sides in its mask
                int c = 10, a = e.width / 2, b = e.width - a, cx = x + c, cy = y + c;
                g.fill(cx - a, cy - a, cx + b, cy + b, e.colour);
                if ((e.mask & 1) != 0) g.fill(cx - a, y, cx + b, cy, e.colour);
                if ((e.mask & 4) != 0) g.fill(cx - a, cy, cx + b, y + 20, e.colour);
                if ((e.mask & 8) != 0) g.fill(x, cy - a, cx, cy + b, e.colour);
                if ((e.mask & 2) != 0) g.fill(cx, cy - a, x + 20, cy + b, e.colour);
                continue;
            }
            g.fill(x, y, x + SLOT, y + SLOT, SLOT_EDGE);
            g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, SLOT_BG);
            ItemStack s = e.shown();
            if (s.isEmpty()) continue;
            g.renderItem(s, x + 1, y + 1);
            g.renderItemDecorations(font, s, x + 1, y + 1);
            if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT && my >= viewTop() && my < viewBottom()) {
                g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x60FFFFFF);
                hover = s;
            }
        }
        g.disableScissor();
        if (contentH > viewBottom() - viewTop()) {
            int view = viewBottom() - viewTop(), bar = Math.max(12, view * view / contentH);
            int by = viewTop() + (view - bar) * scroll / Math.max(1, contentH - view);
            g.fill(left + W - 4, by, left + W - 2, by + bar, EDGE);
        }
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    private ItemStack stackAt(double mx, double my) {
        if (my < viewTop() || my >= viewBottom()) return ItemStack.EMPTY;
        int x0 = left + 8, y0 = viewTop() - scroll;
        for (El e : els) {
            if (!e.isSlot()) continue;
            int x = x0 + e.x, y = y0 + e.y;
            if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) return e.shown();
        }
        return ItemStack.EMPTY;
    }

    /** The example a click on its row (icon or title) opens, else null. */
    private WikiExamples.Example linkAt(double mx, double my) {
        if (my < viewTop() || my >= viewBottom()) return null;
        int x0 = left + 8, y0 = viewTop() - scroll;
        for (El e : els) {
            if (!(e.link instanceof WikiExamples.Example ex)) continue;
            int x = x0 + e.x, y = y0 + e.y, w = e.text != null ? font.width(e.text) : SLOT, h = e.text != null ? 9 : SLOT;
            if (mx >= x && mx < x + w && my >= y - 1 && my < y + h) return ex;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || button == GLFW.GLFW_MOUSE_BUTTON_4) {
            goBack();
            return true;
        }
        var ex = button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? linkAt(mx, my) : null;
        if (ex != null) {
            open(ex);
            return true;
        }
        ItemStack s = stackAt(mx, my);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && !s.isEmpty()) {
            open(s);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int view = viewBottom() - viewTop();
        scroll = (int) Math.max(0, Math.min(Math.max(0, contentH - view), scroll - sy * 20));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = search.visible && search.isFocused();
        if (!typing && key == GLFW.GLFW_KEY_BACKSPACE && (!atIndex() || !history.isEmpty())) {
            goBack();
            return true;
        }
        if (!typing && ClientKeys.WIKI.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
