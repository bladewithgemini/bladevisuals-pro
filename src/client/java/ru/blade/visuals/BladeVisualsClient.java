package ru.blade.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class BladeVisualsClient implements ClientModInitializer {

    private static int comboCount = 0;
    private static long lastHitTime = 0;

    public static boolean customHitboxEnabled = true;
    public static boolean reachCircleEnabled = true;
    public static boolean noHurtCamEnabled = true;
    public static boolean fullBrightEnabled = true;
    public static boolean autoSprintEnabled = true;
    public static boolean targetHudEnabled = true;
    public static boolean bladeHudEnabled = true;
    public static boolean customHandEnabled = true;
    public static float handX = 0.0f;
    public static float handY = -0.10f;
    public static float handZ = 0.0f;
    public static float handScale = 0.90f;

    public static int hitColorMode = 2;
    public static int opacityMode = 0;
    public static int targetHudStyle = 0;

    private static LivingEntity currentTarget = null;
    private static long lastTargetTime = 0;
    private static float animatedHealth = 0f;
    private static double savedGamma = 1.0;
    private static boolean rShiftWasDown = false;

    private static KeyMapping guiKey;

    @Override
    public void onInitializeClient() {
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.bladevisuals.gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.bladevisuals"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = client.getWindow().getWindow();
            boolean rShiftDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if ((guiKey.consumeClick() || (rShiftDown && !rShiftWasDown)) && client.screen == null) {
                client.setScreen(new BladeClickGui());
            }
            rShiftWasDown = rShiftDown;

            if (client.options != null) {
                if (fullBrightEnabled) {
                    if (client.options.gamma().get() < 15.0) {
                        savedGamma = client.options.gamma().get();
                        client.options.gamma().set(16.0);
                    }
                } else if (client.options.gamma().get() > 1.0) {
                    client.options.gamma().set(savedGamma);
                }
            }

            if (autoSprintEnabled && client.player != null && client.options != null) {
                boolean pressingForward = client.options.keyUp.isDown();
                boolean canSprint = !client.player.isShiftKeyDown()
                        && !client.player.isUsingItem()
                        && !client.player.horizontalCollision
                        && client.player.getFoodData().getFoodLevel() > 6;

                if (pressingForward && canSprint) {
                    client.player.setSprinting(true);
                }
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide && player == Minecraft.getInstance().player) {
                comboCount++;
                lastHitTime = System.currentTimeMillis();

                if (entity instanceof LivingEntity living) {
                    currentTarget = living;
                    lastTargetTime = System.currentTimeMillis();
                }
            }
            return InteractionResult.PASS;
        });

        HudRenderCallback.EVENT.register(this::renderAllHuds);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(this::renderWorldVisuals);
    }

    public static int getPanelBackgroundColor() {
        int alpha = switch (opacityMode) {
            case 0 -> 0x73;
            case 1 -> 0x33;
            case 2 -> 0xBF;
            default -> 0xE6;
        };
        return (alpha << 24) | 0x101018;
    }

    private void renderWorldVisuals(WorldRenderContext context) {
        if (!reachCircleEnabled && !customHitboxEnabled) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || context.consumers() == null) return;

        PoseStack poseStack = context.matrixStack();
        if (poseStack == null) return;

        Vec3 camPos = context.camera().getPosition();
        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
        VertexConsumer consumer = context.consumers().getBuffer(RenderType.lines());

        Entity aimedEntity = (client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY)
                ? ((EntityHitResult) client.hitResult).getEntity() : null;

        for (Player target : client.level.players()) {
            if (target == client.player || !target.isAlive() || target.isInvisible()) continue;
            double dist = client.player.distanceTo(target);
            if (dist > 16.0) continue;

            double tx = Mth.lerp(partialTick, target.xo, target.getX()) - camPos.x;
            double ty = Mth.lerp(partialTick, target.yo, target.getY()) - camPos.y;
            double tz = Mth.lerp(partialTick, target.zo, target.getZ()) - camPos.z;

            if (customHitboxEnabled) {
                boolean canHit = (aimedEntity == target) && dist <= 3.1;
                float hr = canHit ? 1.0f : 0.0f;
                float hg = canHit ? 0.1f : 0.9f;
                float hb = canHit ? 0.25f : 1.0f;

                AABB box = target.getBoundingBox().move(-target.getX() + tx, -target.getY() + ty, -target.getZ() + tz);
                ShapeRenderer.renderLineBox(poseStack, consumer, box, hr, hg, hb, 0.95f);
            }

            if (reachCircleEnabled) {
                boolean inReach = dist <= 3.0;
                float cr = 0.0f;
                float cg = inReach ? 1.0f : 0.9f;
                float cb = inReach ? 0.4f : 1.0f;

                poseStack.pushPose();
                poseStack.translate(tx, ty + 0.05, tz);
                Matrix4f matrix = poseStack.last().pose();

                int segments = 60;
                float radius = 3.0f;
                for (int i = 0; i < segments; i++) {
                    double a1 = (2.0 * Math.PI * i) / segments;
                    double a2 = (2.0 * Math.PI * (i + 1)) / segments;
                    consumer.addVertex(matrix, (float) (Math.cos(a1) * radius), 0f, (float) (Math.sin(a1) * radius)).setColor(cr, cg, cb, 0.95f).setNormal(0f, 1f, 0f);
                    consumer.addVertex(matrix, (float) (Math.cos(a2) * radius), 0f, (float) (Math.sin(a2) * radius)).setColor(cr, cg, cb, 0.95f).setNormal(0f, 1f, 0f);
                }
                poseStack.popPose();
            }
        }
    }
    private void renderAllHuds(GuiGraphics gui, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) return;

        if (bladeHudEnabled) renderBladeHud(gui, client);
        if (targetHudEnabled) {
            updateTarget(client);
            renderTargetHud(gui, client);
        }
    }

    private void updateTarget(Minecraft client) {
        if (client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY) {
            Entity hitEntity = ((EntityHitResult) client.hitResult).getEntity();
            if (hitEntity instanceof Player targetPlayer && targetPlayer != client.player) {
                currentTarget = targetPlayer;
                lastTargetTime = System.currentTimeMillis();
            }
        }

        if (currentTarget != null) {
            boolean expired = System.currentTimeMillis() - lastTargetTime > 4000;
            boolean tooFar = client.player.distanceTo(currentTarget) > 25.0f;
            if (!currentTarget.isAlive() || expired || tooFar) {
                currentTarget = null;
            }
        }
    }

    private void renderBladeHud(GuiGraphics gui, Minecraft client) {
        if (System.currentTimeMillis() - lastHitTime > 3500) comboCount = 0;

        int fps = client.getFps();
        int ping = getPing(client);
        String sprintStatus = autoSprintEnabled ? "SPRINT: ON" : "SPRINT: OFF";

        String title = "BLADE VISUALS";
        String stats = "FPS: " + fps + "  |  PING: " + ping + "ms  |  COMBO: " + comboCount + "x  |  " + sprintStatus;

        int x = 10;
        int y = 10;
        int width = Math.max(client.font.width(title), client.font.width(stats)) + 16;
        int height = 28;

        gui.fill(x, y, x + width, y + height, getPanelBackgroundColor());
        gui.fill(x, y, x + 2, y + height, 0xFF00E5FF);

        gui.drawString(client.font, title, x + 8, y + 5, 0xFF00E5FF, true);
        gui.drawString(client.font, stats, x + 8, y + 16, 0xFFFFFFFF, true);
    }

    private void renderTargetHud(GuiGraphics gui, Minecraft client) {
        if (currentTarget == null || client.player == null) return;

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        float hp = Math.max(0f, currentTarget.getHealth());
        float maxHp = Math.max(1f, currentTarget.getMaxHealth());
        animatedHealth += (hp - animatedHealth) * 0.15f;
        float healthPercent = Math.min(1.0f, animatedHealth / maxHp);
        int barColor = healthPercent > 0.5f ? 0xFF00E5FF : (healthPercent > 0.25f ? 0xFFFFB300 : 0xFFFF1744);

        String name = currentTarget.getName().getString();
        if (name.length() > 14) name = name.substring(0, 14) + "...";

        int boxWidth = (targetHudStyle == 1) ? 110 : (targetHudStyle == 2 ? 165 : 148);
        int boxHeight = (targetHudStyle == 1) ? 22 : (targetHudStyle == 2 ? 52 : 44);
        int x = (targetHudStyle == 1) ? (screenWidth / 2) - (boxWidth / 2) : (screenWidth / 2) + 18;
        int y = (targetHudStyle == 1) ? (screenHeight / 2) + 22 : (screenHeight / 2) + 12;

        gui.fill(x, y, x + boxWidth, y + boxHeight, getPanelBackgroundColor());
        gui.fill(x, y, x + 2, y + boxHeight, barColor);

        if (targetHudStyle == 1) {
            gui.drawString(client.font, name, x + 5, y + 4, 0xFFFFFFFF, true);
            String hpStr = String.format("%.1f", hp);
            gui.drawString(client.font, hpStr, x + boxWidth - client.font.width(hpStr) - 5, y + 4, barColor, true);
            gui.fill(x + 4, y + 15, x + boxWidth - 4, y + 18, 0xFF252535);
            gui.fill(x + 4, y + 15, x + 4 + (int) ((boxWidth - 8) * healthPercent), y + 18, barColor);
            return;
        }

        if (currentTarget instanceof AbstractClientPlayer targetPlayer) {
            PlayerFaceRenderer.draw(gui, targetPlayer.getSkin(), x + 6, y + 7, 28);
        } else {
            gui.fill(x + 6, y + 7, x + 34, y + 35, 0xFF252535);
        }

        gui.drawString(client.font, name, x + 39, y + 6, 0xFFFFFFFF, true);

        int barX = x + 39;
        int barY = y + 18;
        int barWidth = boxWidth - 65;
        gui.fill(barX, barY, barX + barWidth, barY + 6, 0xFF252535);
        gui.fill(barX, barY, barX + (int) (barWidth * healthPercent), barY + 6, barColor);

        if (targetHudStyle == 2) {
            float dist = client.player.distanceTo(currentTarget);
            float diff = client.player.getHealth() - hp;
            String diffText = diff >= 0 ? String.format("§a+%.1f", diff) : String.format("§c%.1f", diff);
            gui.drawString(client.font, String.format("%.1f HP (%s§f) %.1fm", hp, diffText, dist), barX, y + 26, 0xFFFFFFFF, true);

            int itemX = x + 6;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack stack = currentTarget.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    gui.renderItem(stack, itemX, y + 35);
                    itemX += 18;
                }
            }
        } else if (targetHudStyle == 3) {
            String status = client.player.getHealth() >= hp ? "§aПобеждаешь" : "§cОсторожно";
            gui.drawString(client.font, status + " §7(" + String.format("%.1f", hp) + ")", barX, y + 27, 0xFFFFFFFF, true);
            if (!currentTarget.getMainHandItem().isEmpty()) gui.renderItem(currentTarget.getMainHandItem(), x + boxWidth - 22, y + 14);
        } else {
            gui.drawString(client.font, String.format("%.1f HP", hp), barX, y + 27, 0xFFB0BEC5, true);
            if (!currentTarget.getMainHandItem().isEmpty()) gui.renderItem(currentTarget.getMainHandItem(), x + boxWidth - 22, y + 14);
        }
    }

    private int getPing(Minecraft client) {
        if (client.getConnection() == null || client.player == null) return 0;
        PlayerInfo entry = client.getConnection().getPlayerInfo(client.player.getUUID());
        return entry != null ? entry.getLatency() : 0;
    }

    public static class BladeClickGui extends Screen {
        protected BladeClickGui() { super(Component.literal("BladeVisuals Menu")); }

        @Override
        protected void init() {
            int cx = this.width / 2;
            int y = this.height / 2 - 115;

            this.addRenderableWidget(Button.builder(Component.literal("CustomHitbox: " + (customHitboxEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                customHitboxEnabled = !customHitboxEnabled;
                b.setMessage(Component.literal("CustomHitbox: " + (customHitboxEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("ReachCircle: " + (reachCircleEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                reachCircleEnabled = !reachCircleEnabled;
                b.setMessage(Component.literal("ReachCircle: " + (reachCircleEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 24, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("NoHurtCam: " + (noHurtCamEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                noHurtCamEnabled = !noHurtCamEnabled;
                b.setMessage(Component.literal("NoHurtCam: " + (noHurtCamEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 48, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("FullBright: " + (fullBrightEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                fullBrightEnabled = !fullBrightEnabled;
                b.setMessage(Component.literal("FullBright: " + (fullBrightEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 72, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("AutoSprint: " + (autoSprintEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                autoSprintEnabled = !autoSprintEnabled;
                b.setMessage(Component.literal("AutoSprint: " + (autoSprintEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 96, 170, 20).build());

            this.addRenderableWidget(Button.builder(getHitColorText(), b -> {
                hitColorMode = (hitColorMode + 1) % 5;
                b.setMessage(getHitColorText());
            }).bounds(cx - 85, y + 120, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("TargetHUD: " + (targetHudEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                targetHudEnabled = !targetHudEnabled;
                b.setMessage(Component.literal("TargetHUD: " + (targetHudEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 144, 170, 20).build());

            this.addRenderableWidget(Button.builder(getStyleText(), b -> {
                targetHudStyle = (targetHudStyle + 1) % 4;
                b.setMessage(getStyleText());
            }).bounds(cx - 85, y + 168, 170, 20).build());

            this.addRenderableWidget(Button.builder(Component.literal("Blade HUD: " + (bladeHudEnabled ? "§aВКЛ" : "§cВЫКЛ")), b -> {
                bladeHudEnabled = !bladeHudEnabled;
                b.setMessage(Component.literal("Blade HUD: " + (bladeHudEnabled ? "§aВКЛ" : "§cВЫКЛ")));
            }).bounds(cx - 85, y + 192, 170, 20).build());

            this.addRenderableWidget(Button.builder(getOpacityText(), b -> {
                opacityMode = (opacityMode + 1) % 4;
                b.setMessage(getOpacityText());
            }).bounds(cx - 85, y + 216, 170, 20).build());
        }

        private Component getHitColorText() {
            String[] c = {"§cВаниль", "§dМалиновый", "§bНеон-голубой", "§6Золотой", "§5Фиолетовый"};
                        return Component.literal("HitColor: " + c[hitColorMode]);
        }

        private Component getStyleText() {
            String[] s = {"§bКлассика", "§bМинимал", "§bАнархия / ФТ", "§bДуэльный"};
            return Component.literal("Стиль Target: " + s[targetHudStyle]);
        }

        private Component getOpacityText() {
            String[] o = {"§bСтекло (45%)", "§bУльтра (20%)", "§bСредний (75%)", "§bПлотный (90%)"};
            return Component.literal("Фон: " + o[opacityMode]);
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float delta) {
            int cx = this.width / 2;
            int topY = this.height / 2 - 138;
            gui.fill(cx - 100, topY, cx + 100, topY + 266, getPanelBackgroundColor());
            gui.fill(cx - 100, topY, cx + 100, topY + 2, 0xFF00E5FF);
            gui.drawCenteredString(this.font, "§b§lBLADE VISUALS §7", cx, topY + 10, 0xFFFFFFFF);
            super.render(gui, mouseX, mouseY, delta);
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}

