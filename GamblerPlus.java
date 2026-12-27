package sk.gamblerplus;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class GamblerPlus implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gamblerplus", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.gamblerplus.open", InputConstants.Type.KEYSYM, InputConstants.KEY_M, category));
        Store.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Plus.tick();
            while (open.consumeClick()) client.gui.setScreen(new PlusScreen());
        });
    }
}
