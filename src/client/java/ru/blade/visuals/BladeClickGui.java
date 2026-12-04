package ru.blade.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class BladeClickGui extends Screen {

    private static final List<Panel> panels = new ArrayList<>();
    private float openProgress = 0f;

    public BladeClickGui() {
        super(Component.literal("BladeVisuals ClickGUI"));
    }

    @Override
    protected void init() {
        if (panels.isEmpty()) {
            int startX = Math.max(20, (this.width - 370) / 2);
            int startY = Math.max(30, (this.height - 210) / 2);

            Panel combat = new Panel("COMBAT & WORLD", startX, startY);
            combat.add("CustomHitbox", () -> BladeVisualsClient.customHitboxEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.customHitboxEnabled = !BladeVisualsClient.customHitboxEnabled,
                    () -> BladeVisualsClient.customHitboxEnabled);
            combat.add("ReachCircle", () -> BladeVisualsClient.reachCircleEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.reachCircleEnabled = !BladeVisualsClient.reachCircleEnabled,
                    () -> BladeVisualsClient.reachCircleEnabled);
            combat.add("HitColor", () -> {
                        String[] c = {"§7Ваниль", "§dМалина", "§bНеон", "§6Золото", "§5Фиолет"};
                        return c[BladeVisualsClient.hitColorMode];
                    },
                    () -> BladeVisualsClient.hitColorMode = (BladeVisualsClient.hitColorMode + 1) % 5,
                    () -> BladeVisualsClient.hitColorMode != 0);

            Panel player = new Panel("PLAYER & VISUAL", startX + 125, startY);
            player.add("AutoSprint", () -> BladeVisualsClient.autoSprintEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.autoSprintEnabled = !BladeVisualsClient.autoSprintEnabled,
                    () -> BladeVisualsClient.autoSprintEnabled);
            player.add("NoHurtCam", () -> BladeVisualsClient.noHurtCamEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.noHurtCamEnabled = !BladeVisualsClient.noHurtCamEnabled,
                    () -> BladeVisualsClient.noHurtCamEnabled);
            player.add("FullBright", () -> BladeVisualsClient.fullBrightEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.fullBrightEnabled = !BladeVisualsClient.fullBrightEnabled,
                    () -> BladeVisualsClient.fullBrightEnabled);
                        player.add("Небо", () -> {
                        String[] sky = {"§7Ваниль", "§bНеон", "§dКибер", "§cКровь", "§8Космос"};
                        return sky[BladeVisualsClient.customSkyMode];
                    },
                    () -> BladeVisualsClient.customSkyMode = (BladeVisualsClient.customSkyMode + 1) % 5,
                    () -> BladeVisualsClient.customSkyMode = (BladeVisualsClient.customSkyMode + 4) % 5,
                    () -> BladeVisualsClient.customSkyMode != 0);


            Panel hud = new Panel("HUD & STYLE", startX + 250, startY);
            hud.add("TargetHUD", () -> BladeVisualsClient.targetHudEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.targetHudEnabled = !BladeVisualsClient.targetHudEnabled,
                    () -> BladeVisualsClient.targetHudEnabled);
            hud.add("Стиль Target", () -> {
                        String[] s = {"§bКлассика", "§bМинимал", "§bФТ / Анарх", "§bДуэль"};
                        return s[BladeVisualsClient.targetHudStyle];
                    },
                    () -> BladeVisualsClient.targetHudStyle = (BladeVisualsClient.targetHudStyle + 1) % 4,
                    () -> true);
            hud.add("Blade HUD", () -> BladeVisualsClient.bladeHudEnabled ? "§aВКЛ" : "§7ВЫКЛ",
                    () -> BladeVisualsClient.bladeHudEnabled = !BladeVisualsClient.bladeHudEnabled,
                    () -> BladeVisualsClient.bladeHudEnabled);
            hud.add("Прозрачность", () -> {
                        String[] o = {"§bСтекло", "§bУльтра", "§bСредний", "§bПлотный"};
                        return o[BladeVisualsClient.opacityMode];
                    },
                    () -> BladeVisualsClient.opacityMode = (BladeVisualsClient.opacityMode + 1) % 4,
                    () -> true);

            panels.add(combat);
            panels.add(player);
            panels.add(hud);
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float delta) {
        openProgress = Math.min(1.0f, openProgress + 0.12f);

        // Легкое затемнение экрана с неоновым заголовком внизу
        gui.fill(0, 0, this.width, this.height, 0x4405050A);
        gui.drawCenteredString(this.font, "§b§lBLADE VISUALS §7| §fПеретаскивай панели мышкой • ESC для выхода", this.width / 2, this.height - 20, 0xFFFFFFFF);

        for (Panel panel : panels) {
            panel.render(gui, this.font, mouseX, mouseY, openProgress);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            if (panels.get(i).mouseClicked(mouseX, mouseY, button)) {
                Panel clicked = panels.remove(i);
                panels.add(clicked);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (Panel panel : panels) {
            panel.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        for (Panel panel : panels) {
            if (panel.dragging) {
                panel.x = (int) mouseX - panel.dragOffsetX;
                panel.y = (int) mouseY - panel.dragOffsetY;
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class Panel {
        String title;
        int x, y;
        int width = 116;
        int headerHeight = 20;
        int itemHeight = 22;
        boolean dragging = false;
        int dragOffsetX, dragOffsetY;
        List<ModuleItem> items = new ArrayList<>();

        Panel(String title, int x, int y) {
            this.title = title;
            this.x = x;
            this.y = y;
        }

        void add(String name, Supplier<String> status, Runnable action, Supplier<Boolean> active) {
            items.add(new ModuleItem(name, status, action, active));
        }

        void render(GuiGraphics gui, net.minecraft.client.gui.Font font, int mouseX, int mouseY, float anim) {
            int animOffset = (int) ((1.0f - anim) * -12);
            int drawY = this.y + animOffset;
            int totalHeight = headerHeight + items.size() * itemHeight + 4;

            // Основной стеклянный фон и неоновая шапка
            gui.fill(x, drawY, x + width, drawY + totalHeight, BladeVisualsClient.getPanelBackgroundColor());
            gui.fill(x, drawY, x + width, drawY + headerHeight, 0xDD0B0C12);
            gui.fill(x, drawY, x + width, drawY + 2, 0xFF00E5FF);

            // Тонкая неоновая рамка по краям панели
            gui.fill(x, drawY, x + 1, drawY + totalHeight, 0x5500E5FF);
            gui.fill(x + width - 1, drawY, x + width, drawY + totalHeight, 0x5500E5FF);
            gui.fill(x, drawY + totalHeight - 1, x + width, drawY + totalHeight, 0x5500E5FF);

            gui.drawCenteredString(font, "§b§l" + title, x + width / 2, drawY + 6, 0xFFFFFFFF);

            int curY = drawY + headerHeight + 2;
            for (ModuleItem item : items) {
                boolean hovered = mouseX >= x + 3 && mouseX <= x + width - 3 && mouseY >= curY && mouseY <= curY + itemHeight - 2;
                boolean isOn = item.active.get();

                int rowBg = isOn ? (hovered ? 0x5500E5FF : 0x3300E5FF) : (hovered ? 0x33FFFFFF : 0x1AFFFFFF);
                gui.fill(x + 4, curY, x + width - 4, curY + itemHeight - 2, rowBg);

                if (isOn) {
                    gui.fill(x + 4, curY, x + 6, curY + itemHeight - 2, 0xFF00E5FF);
                }

                gui.drawString(font, item.name, x + 9, curY + 6, isOn ? 0xFFFFFFFF : 0xFFB0BEC5, true);
                String st = item.status.get();
                gui.drawString(font, st, x + width - font.width(st) - 7, curY + 6, 0xFFFFFFFF, true);

                curY += itemHeight;
            }
        }

        boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + headerHeight) {
                dragging = true;
                dragOffsetX = (int) mouseX - x;
                dragOffsetY = (int) mouseY - y;
                return true;
            }
            int curY = y + headerHeight + 2;
            for (ModuleItem item : items) {
                if (button == 0 && mouseX >= x + 4 && mouseX <= x + width - 4 && mouseY >= curY && mouseY <= curY + itemHeight - 2) {
                    item.action.run();
                    return true;
                }
                curY += itemHeight;
            }
            return false;
        }
    }

    private record ModuleItem(String name, Supplier<String> status, Runnable action, Supplier<Boolean> active) {}
}
