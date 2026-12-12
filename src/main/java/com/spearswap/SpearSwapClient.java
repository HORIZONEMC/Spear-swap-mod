package com.spearswap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class SpearSwapClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    public static boolean enabled = true;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.spearswap.toggle", GLFW.GLFW_KEY_X, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (toggleKey.wasPressed()) {
                enabled = !enabled;
                client.player.sendMessage(
                        Text.literal("Spear Swap: " + (enabled ? "ON" : "OFF")), true);
            }
        });
    }

    private static boolean isSpear(ItemStack s) {
        if (s.isEmpty()) return false;
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith("_spear");
    }

    private static float cooldown(ClientPlayerEntity p, ItemStack s) {
        return p.getItemCooldownManager().getCooldownProgress(s, 0f);
    }

    // Mixin se har left click (attack) par chalta hai
    public static void swapToBestSpear(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) return;
        if (client.currentScreen != null) return;

        var inv = player.getInventory();
        int cur = inv.getSelectedSlot();
        ItemStack curStack = inv.getStack(cur);
        boolean curIsSpear = isSpear(curStack);
        float curCd = curIsSpear ? cooldown(player, curStack) : Float.MAX_VALUE;

        int best = -1;
        float bestCd = Float.MAX_VALUE;
        for (int i = 0; i < 36; i++) {
            if (i == cur) continue;
            ItemStack s = inv.getStack(i);
            if (!isSpear(s)) continue;
            float cd = cooldown(player, s);
            if (cd < bestCd) {
                bestCd = cd;
                best = i;
            }
        }

        if (best == -1) return;
        if (curIsSpear && curCd < bestCd) return;

        if (best < 9) {
            inv.setSelectedSlot(best);
        } else {
            client.interactionManager.clickSlot(
                    player.playerScreenHandler.syncId,
                    best, cur, SlotActionType.SWAP, player);
        }
        player.sendMessage(Text.literal("Spear Swap -> slot " + best), true);
    }
        }
