package com.example.payanim;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PayAnim implements ClientModInitializer {
    // Anchored to the start, so players typing this in public chat don't trigger it
    private static final Pattern PAID = Pattern.compile(
        "^\\.?(\\w{1,16}) paid you \\$ ?([\\d.,]+ ?[KMBT]?)", Pattern.CASE_INSENSITIVE);
    private static final long LENGTH_MS = 3500;

    private static String name = "";
    private static String amount = "";
    private static long start = 0;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String text = message.getString().replaceAll("\u00a7.", "").trim();
            Matcher m = PAID.matcher(text);
            if (m.find()) play(m.group(1), m.group(2));
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("paytest").executes(c -> {
                play("Steve", "2.5M");
                return 1;
            })));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("payanim", "popup"), PayAnim::render);
    }

    private static void play(String who, String money) {
        name = who;
        amount = money;
        start = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.2f);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        long t = System.currentTimeMillis() - start;
        if (t > LENGTH_MS) return;
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth();
        int h = g.guiHeight();

        // Raining gold
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        for (int i = 0; i < 40; i++) {
            int x = (i * 97 + 13) % Math.max(1, w);
            int y = (int) (t * (0.10 + (i % 5) * 0.025)) - (i * 37 % 120) - 16;
            if (y < h) g.renderFakeItem(gold, x, y);
        }

        // Text pops in with a bounce, then shrinks away
        float in = Math.min(1f, t / 400f) - 1f;
        float scale = 1f + 2.7f * in * in * in + 1.7f * in * in;
        if (t > LENGTH_MS - 400) scale *= (LENGTH_MS - t) / 400f;

        g.pose().pushMatrix();
        g.pose().translate(w / 2f, h / 4f);
        g.pose().scale(scale * 3f, scale * 3f);
        g.drawCenteredString(mc.font, "+$" + amount, 0, -9, 0xFF55FF55);
        g.pose().scale(0.45f, 0.45f);
        g.drawCenteredString(mc.font, name + " paid you!", 0, 8, 0xFFFFFFFF);
        g.pose().popMatrix();
    }
}
