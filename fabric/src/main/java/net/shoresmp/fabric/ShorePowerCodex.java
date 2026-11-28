package net.shoresmp.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.text.Text;
import net.shoresmp.core.PowerLore;
import org.lwjgl.glfw.GLFW;

/** Read-only comparison of the power lore on items currently in the local player's inventory. */
final class ShorePowerCodex extends Screen {
    private static final int TEXT = 0xFFF4F5F7, MUTED = 0xFFA8ADB6;
    private record Item(String name, PowerLore.Details power) {}
    private record Button(float x, float y, float w, float h, Runnable action) {
        boolean contains(float px, float py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final Screen parent;
    private final ShoreUi ui = new ShoreUi();
    private final List<Button> buttons = new ArrayList<>();
    private List<Item> items = List.of();
    private Object owner;
    private Object connection;
    private Object world;
    private int left = -1, right = -1;
    private int focusedCard;
    private float mouseX, mouseY;
    private int accent, edge, surface;

    ShorePowerCodex(Screen parent) {
        super(Text.literal("Power Codex"));
        this.parent = parent;
    }

    @Override protected void init() {
        if (!sameInventory() || items.isEmpty()) refresh();
    }

    @Override public void tick() {
        if (!sameInventory()) refresh();
    }

    private boolean sameInventory() {
        return owner == client.player && connection == client.getNetworkHandler() && world == client.world;
    }

    void refresh() {
        Item previousLeft = selected(left), previousRight = selected(right);
        boolean sameSession = sameInventory();
        owner = client.player;
        connection = client.getNetworkHandler();
        world = client.world;
        var result = new ArrayList<Item>();
        if (client.player != null) {
            var inventory = client.player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                var stack = inventory.getStack(slot);
                if (stack.isEmpty()) continue;
                var lore = stack.get(DataComponentTypes.LORE);
                if (lore == null) continue;
                PowerLore.Details power = PowerLore.find(lore.lines().stream().limit(48).map(Text::getString).toList());
                if (power == null) continue;
                var entry = new Item(stack.getName().getString(), power);
                // Ignore an identical copy; find two different powers, not merely two occupied slots.
                if (!result.contains(entry)) result.add(entry);
            }
        }
        items = List.copyOf(result);
        left = sameSession && previousLeft != null ? items.indexOf(previousLeft) : -1;
        right = sameSession && previousRight != null ? items.indexOf(previousRight) : -1;
        if (!items.isEmpty() && left < 0) left = right == 0 && items.size() > 1 ? 1 : 0;
        if (items.size() < 2) right = -1;
        else if (right < 0 || right == left) right = left == 0 ? 1 : 0;
        buttons.clear();
    }

    private Item selected(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    private void cycle(int side, int step) {
        focusedCard = side;
        int current = side == 0 ? left : right, other = side == 0 ? right : left;
        if (current < 0 || items.size() < 3) return;
        int next = Math.floorMod(current + step, items.size());
        if (next == other) next = Math.floorMod(next + step, items.size());
        if (side == 0) left = next; else right = next;
        buttons.clear();
    }

    @Override public void render(DrawContext ctx,int gx,int gy,float delta) {
        var config = ShoreClient.config;
        var window = client.getWindow();
        float unit = Math.min(ShoreUi.unit(client, config.menuScale),
                Math.min(window.getFramebufferWidth()/560f, window.getFramebufferHeight()/330f));
        ui.begin(ctx, Math.max(0.01f, unit));
        ui.sans = false;
        ui.noBold = true;
        try {
            mouseX = ui.fromGui(gx); mouseY = ui.fromGui(gy);
            accent = 0xFF000000 | config.accent;
            edge = 0xFF000000 | config.menuEdge;
            surface = 0xFF000000 | config.menuSurface;
            buttons.clear();
            float x = (ui.W - 532) / 2, y = (ui.H - 306) / 2;
            ui.rect(0, 0, ui.W, ui.H, 0x77000000);
            ui.outline(x, y, 532, 306, 14, edge, 0xFF000000 | config.menuBackgroundColor);
            ui.icon("items", x+18, y+18, 23, accent);
            ui.text("Power Codex", true, 18, x+51, y+16, TEXT, 358);
            ui.text("Compare the abilities on items in your inventory.", false, 12, x+51, y+38, MUTED, 430);
            button("Back", x+450, y+17, 64, 27, this::close);
            card(0, selected(left), x+18, y+62, 242, 194);
            card(1, selected(right), x+272, y+62, 242, 194);
            ui.text("Cooldowns are listed values, not live timers.", false, 11,
                    x+18, y+273, MUTED, 350);
            button("Rescan inventory", x+385, y+265, 129, 27, this::refresh);
        } finally {
            ui.end();
        }
    }

    private void card(int side, Item item, float x, float y, float w, float h) {
        ui.outline(x, y, w, h, 10, side == focusedCard ? accent : edge, surface);
        ui.text(side == 0 ? "ITEM A" : "ITEM B", true, 11, x+13, y+13, MUTED, w-26);
        if (item == null) {
            ui.text("No power item found", true, 13, x+13, y+43, TEXT, w-26);
            ui.text("Carry another custom item with power lore.", false, 11,
                    x+13, y+64, MUTED, w-26);
            return;
        }

        int index = side == 0 ? left : right;
        ui.text((index+1) + " / " + items.size(), false, 11, x+120, y+13, MUTED, 38);
        if (items.size() >= 3) {
            button("<", x+w-68, y+8, 25, 22, () -> cycle(side, -1));
            button(">", x+w-37, y+8, 25, 22, () -> cycle(side, 1));
        }
        ui.text(item.name(), true, 15, x+13, y+40, TEXT, w-26);
        String trigger = nonempty(item.power().trigger(), "Not listed");
        ui.text("Trigger: " + trigger, false, 12, x+13, y+66, accent, w-26);
        ui.hline(x+13, y+86, w-26, edge);
        drawDescription(nonempty(item.power().description(), "No description in the item tooltip."),
                x+13, y+96, w-26);
        ui.hline(x+13, y+h-33, w-26, edge);
        ui.text("Cooldown: " + nonempty(item.power().listedCooldown(), "Not listed"),
                false, 12, x+13, y+h-23, TEXT, w-26);
    }

    private String descriptionA, descriptionB;
    private List<String> linesA = List.of(), linesB = List.of();
    private float previousUnit, previousFontScale;
    private void drawDescription(String description, float x, float y, float w) {
        float scale = ShoreClient.config.menuFontScale;
        if (previousUnit != ui.u || previousFontScale != scale) {
            descriptionA = descriptionB = null;
            previousUnit = ui.u;
            previousFontScale = scale;
        }
        List<String> lines;
        if (Objects.equals(descriptionA, description)) lines = linesA;
        else if (Objects.equals(descriptionB, description)) lines = linesB;
        else {
            lines = wrap(description, w);
            descriptionB = descriptionA; linesB = linesA;
            descriptionA = description; linesA = lines;
        }
        for (int i = 0; i < lines.size(); i++) ui.text(lines.get(i), false, 11, x, y+i*14, TEXT, w);
    }

    private List<String> wrap(String description, float width) {
        // Work is bounded and only reruns for a new item or screen scale.
        String bounded = description.codePointCount(0, description.length()) <= 512 ? description
                : description.substring(0, description.offsetByCodePoints(0, 511)) + "…";
        String remaining = bounded.strip();
        var lines = new ArrayList<String>();
        while (!remaining.isEmpty() && lines.size() < 4) {
            if (ui.width(remaining, false, 11) <= width || lines.size() == 3) {
                lines.add(remaining); // ShoreUi adds an ellipsis if the final row overflows.
                break;
            }
            int length = 0, whitespace = -1;
            for (int i = 0; i < remaining.length(); ) {
                int cp = remaining.codePointAt(i), end = i + Character.charCount(cp);
                if (ui.width(remaining.substring(0,end), false, 11) > width) break;
                if (Character.isWhitespace(cp)) whitespace = i;
                length = end;
                i = end;
            }
            if (length == 0) length = Character.charCount(remaining.codePointAt(0));
            if (whitespace > 0) length = whitespace;
            lines.add(remaining.substring(0,length).stripTrailing());
            remaining = remaining.substring(length).stripLeading();
        }
        return List.copyOf(lines);
    }

    private void button(String label, float x, float y, float w, float h, Runnable action) {
        var button = new Button(x,y,w,h,action);
        buttons.add(button);
        boolean hovered = button.contains(mouseX,mouseY);
        ui.outline(x,y,w,h,6,hovered ? accent : edge,
                hovered ? ShoreUi.mix(surface, 0xFFFFFFFF, 0.10f) : surface);
        ui.centered(label, false, 11, x+w/2, y+(h-11)/2, TEXT, w-8);
    }

    private static String nonempty(String value,String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    @Override public boolean mouseClicked(Click click,boolean doubled){
        if(click.button()!=0)return true;
        float x = ui.fromGui(click.x()), y = ui.fromGui(click.y());
        for (Button button : buttons) {
            if (!button.contains(x,y)) continue;
            button.action().run();
            break;
        }
        return true;
    }

    @Override public boolean keyPressed(KeyInput input){
        return switch (input.key()) {
            case GLFW.GLFW_KEY_TAB -> { focusedCard = 1-focusedCard; yield true; }
            case GLFW.GLFW_KEY_LEFT -> { cycle(focusedCard, -1); yield true; }
            case GLFW.GLFW_KEY_RIGHT -> { cycle(focusedCard, 1); yield true; }
            default -> super.keyPressed(input);
        };
    }

    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
