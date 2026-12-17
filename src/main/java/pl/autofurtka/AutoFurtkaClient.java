package pl.autofurtka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AutoFurtkaClient implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("autofurtka", "main"));
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofurtka.toggle", GLFW.GLFW_KEY_G, category));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofurtka.menu", GLFW.GLFW_KEY_H, category));
        Builder builder = new Builder();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                config.enabled = !config.enabled;
                config.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("AutoFurtka: " + (config.enabled ? "§aWŁĄCZONA" : "§cWYŁĄCZONA")), true);
                }
            }
            while (menu.wasPressed()) {
                client.setScreen(new MenuScreen(client));
            }
            builder.tick(client);
        });
    }
}
