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
    private static boolean enabled = true;
    private static boolean wasAttackDown = false;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.spearswap.toggle", GLFW.GLFW_KEY_L, KeyBinding.Category.MISC));

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            ClientPlayerEntity player = client.player;
            if (player == null || client.interactionManager == null) return;

            while (toggleKey.wasPressed()) {
                if (isShiftDown(client)) {
                    enabled = !enabled;
                    player.sendMessage(Text.literal("Spear Swap: " + (enabled ? "ON" : "OFF")), true);
                }
            }

            boolean down = client.options.attackKey.isPressed();
            boolean justPressed = down && !wasAttackDown;
            wasAttackDown = down;

            if (!enabled || !justPressed || client.currentScreen != null) return;
            swapToBestSpear(client, player);
        });
    }

    private static boolean isShiftDown(MinecraftClient client) {
        long h = client.getWindow().getHandle();
        return GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private static boolean isSpear(ItemStack s) {
        if (s.isEmpty()) return false;
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith("_spear");
    }

    private static float cooldown(ClientPlayerEntity p, ItemStack s) {
        return p.getItemCooldownManager().getCooldownProgress(s, 0f);
    }

    private static void swapToBestSpear(MinecraftClient client, ClientPlayerEntity player) {
        var inv = player.getInventory();
        int cur = inv.getSelectedSlot();

        int bestSlot = -1;
        float bestCd = Float.MAX_VALUE;

        ItemStack curStack = inv.getStack(cur);
        if (isSpear(curStack)) {
            bestSlot = cur;
            bestCd = cooldown(player, curStack);
        }

        for (int i = 0; i < 36; i++) {
            if (i == cur) continue;
            ItemStack s = inv.getStack(i);
            if (!isSpear(s)) continue;
            float cd = cooldown(player, s);
            if (cd < bestCd) {
                bestCd = cd;
                bestSlot = i;
            }
        }

        if (bestSlot == -1 || bestSlot == cur) return;

        if (bestSlot < 9) {
            inv.setSelectedSlot(bestSlot);
        } else {
            client.interactionManager.clickSlot(
                    player.playerScreenHandler.syncId,
                    bestSlot, cur, SlotActionType.SWAP, player);
        }
    }
            }
