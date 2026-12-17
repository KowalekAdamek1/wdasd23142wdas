package pl.autofurtka;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class MenuScreen extends Screen {
    private final Config config = AutoFurtkaClient.config;
    private final Block lookedAt;
    private int index = 0;

    public MenuScreen(MinecraftClient client) {
        super(Text.literal("AutoFurtka"));
        Block target = null;
        if (client.world != null && client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            target = client.world.getBlockState(hit.getBlockPos()).getBlock();
        }
        this.lookedAt = target;
    }

    @Override
    protected void init() {
        Config.Rule rule = config.rules.get(index);
        int left = width / 2 - 155;

        button(left, 30, 40, "<", () -> index = (index + config.rules.size() - 1) % config.rules.size());
        button(left + 45, 30, 40, ">", () -> index = (index + 1) % config.rules.size());
        button(left + 180, 30, 60, "Dodaj", () -> {
            config.rules.add(new Config.Rule());
            index = config.rules.size() - 1;
        });
        button(left + 245, 30, 65, "Usuń", () -> {
            if (config.rules.size() > 1) config.rules.remove(index);
            index = Math.min(index, config.rules.size() - 1);
        });

        field(left, 66, rule.detect, value -> rule.detect = value);
        button(left + 210, 66, 100, "Z celownika", () -> {
            if (lookedAt != null) rule.detect = Registries.BLOCK.getId(lookedAt).toString();
        });

        field(left, 102, rule.place, value -> rule.place = value);
        button(left + 210, 102, 100, "Z ręki", () -> {
            if (client.player != null && client.player.getMainHandStack().getItem() instanceof BlockItem item) {
                rule.place = Registries.BLOCK.getId(item.getBlock()).toString();
            }
        });

        button(left, 128, 310, "Otwieraj po postawieniu: " + yesNo(rule.open), () -> rule.open = !rule.open);
        button(left, 154, 152, "Mod: " + (config.enabled ? "WŁĄCZONY" : "WYŁĄCZONY"), () -> config.enabled = !config.enabled);
        button(left + 158, 154, 152, "Cel: " + (config.onlyCrosshair ? "tylko celownik" : "cały zasięg"),
                () -> config.onlyCrosshair = !config.onlyCrosshair);
        button(left, 178, 152, "Zasięg: " + config.range, () -> config.range = config.range % 5 + 1);
        button(left + 158, 178, 152, "Opóźnienie: " + config.delay + " ticków",
                () -> config.delay = config.delay >= 20 ? 2 : config.delay + 2);
        button(left + 80, 206, 150, "Gotowe", null);
    }

    private static String yesNo(boolean value) {
        return value ? "TAK" : "NIE";
    }

    /** action == null zamyka menu. */
    private void button(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            if (action == null) {
                close();
            } else {
                action.run();
                clearAndInit();
            }
        }).dimensions(x, y, w, 20).build());
    }

    private void field(int x, int y, String value, java.util.function.Consumer<String> onChange) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x + 22, y, 180, 20, Text.literal("id bloku"));
        field.setMaxLength(100);
        field.setText(value);
        field.setChangedListener(onChange);
        addDrawableChild(field);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Config.Rule rule = config.rules.get(index);
        int left = width / 2 - 155;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                "Reguła " + (index + 1) + "/" + config.rules.size(), left + 132, 36, 0xFFFFFFFF);
        label(context, "Wykryj ten blok:", rule.detect, left, 55, 68);
        label(context, "Postaw na nim:", rule.place, left, 91, 104);
    }

    private void label(DrawContext context, String text, String id, int x, int textY, int iconY) {
        Block block = Builder.block(id);
        context.drawTextWithShadow(textRenderer, block == null ? text + " §c(zły blok)" : text, x + 22, textY, 0xFFFFFFFF);
        if (block != null) context.drawItem(new ItemStack(block), x, iconY);
    }

    @Override
    public void removed() {
        config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
