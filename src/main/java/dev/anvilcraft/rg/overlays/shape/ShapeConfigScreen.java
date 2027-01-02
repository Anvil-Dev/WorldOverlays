package dev.anvilcraft.rg.overlays.shape;

import dev.anvilcraft.rg.api.client.gui.RGConfigScreen;
import dev.anvilcraft.rg.overlays.WorldOverlays;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive GUI screen for managing WorldOverlays' persistent 3D geometric shapes
 * (add, edit, toggle, snap-to-player, duplicate, remove).
 */
public class ShapeConfigScreen extends Screen {
    private static final int HEADER_HEIGHT = 36;
    private static final int FOOTER_HEIGHT = 34;
    private static final int ROW_HEIGHT = 26;

    private final @Nullable Screen parent;
    private final List<RowDisplay> rows = new ArrayList<>();
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private int scrollTrackRight = 0;

    public ShapeConfigScreen(@Nullable Screen parent) {
        super(Component.translatableWithFallback("world_overlays.gui.shapes.title", "WorldOverlays — 3D Shapes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.rebuildLayout();
    }

    private void rebuildLayout() {
        this.clearWidgets();
        this.rows.clear();

        int contentWidth = Math.min(600, this.width - 34);
        int left = (this.width - contentWidth) / 2;
        int rightX = left + contentWidth;
        this.scrollTrackRight = rightX + 5;
        int listTop = HEADER_HEIGHT + 6;
        int listBottom = this.height - FOOTER_HEIGHT - 6;
        int visibleHeight = Math.max(ROW_HEIGHT, listBottom - listTop);

        List<ShapeConfig> shapes = ShapeManager.getInstance().getShapes();
        int totalHeight = shapes.size() * ROW_HEIGHT;
        this.maxScroll = Math.max(0, totalHeight - visibleHeight);
        this.scrollOffset = Math.clamp(this.scrollOffset, 0, this.maxScroll);

        for (int i = 0; i < shapes.size(); i++) {
            int rowY = listTop + i * ROW_HEIGHT - this.scrollOffset;
            if (rowY < listTop - 2 || rowY + ROW_HEIGHT - 2 > listBottom + 2) {
                continue;
            }
            ShapeConfig shape = shapes.get(i);

            int delW = 20;
            int dupW = 34;
            int editW = 36;
            int snapW = 38;
            int toggleW = 34;
            int gap = 3;

            int delX = rightX - delW;
            int dupX = delX - gap - dupW;
            int editX = dupX - gap - editW;
            int snapX = editX - gap - snapW;
            int toggleX = snapX - gap - toggleW;

            Component toggleLabel = (shape.enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF)
                .copy()
                .withStyle(shape.enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
            Button toggleBtn = Button.builder(
                toggleLabel,
                b -> {
                    shape.enabled = !shape.enabled;
                    ShapeManager.getInstance().save();
                    this.rebuildLayout();
                }
            ).bounds(toggleX, rowY + 2, toggleW, 20).build();
            this.addRenderableWidget(toggleBtn);

            Button snapBtn = Button.builder(
                Component.translatableWithFallback("world_overlays.gui.shapes.snap", "Snap")
                    .withStyle(shape.snapToPlayer ? ChatFormatting.AQUA : ChatFormatting.GRAY),
                b -> {
                    shape.snapToPlayer = !shape.snapToPlayer;
                    if (!shape.snapToPlayer && this.minecraft != null && this.minecraft.player != null) {
                        Vec3 p = this.minecraft.player.position();
                        shape.centerX = Math.floor(p.x) + 0.5;
                        shape.centerY = Math.floor(p.y);
                        shape.centerZ = Math.floor(p.z) + 0.5;
                    }
                    ShapeManager.getInstance().invalidateCache(shape);
                    ShapeManager.getInstance().save();
                    this.rebuildLayout();
                }
            ).bounds(snapX, rowY + 2, snapW, 20).build();
            this.addRenderableWidget(snapBtn);

            Button editBtn = Button.builder(
                Component.translatableWithFallback("world_overlays.gui.shapes.edit", "Edit"),
                b -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ShapeEditScreen(this, shape, false));
                    }
                }
            ).bounds(editX, rowY + 2, editW, 20).build();
            this.addRenderableWidget(editBtn);

            Button dupBtn = Button.builder(
                Component.translatableWithFallback("world_overlays.gui.shapes.dup", "Dup"),
                b -> {
                    String suffix = Component.translatableWithFallback(
                        "world_overlays.gui.shapes.copy_suffix",
                        " Copy"
                    ).getString();
                    ShapeManager.getInstance().addShape(shape.copy(suffix));
                    this.rebuildLayout();
                }
            ).bounds(dupX, rowY + 2, dupW, 20).build();
            this.addRenderableWidget(dupBtn);

            Button delBtn = Button.builder(
                Component.literal("X").withStyle(ChatFormatting.RED),
                b -> {
                    ShapeManager.getInstance().removeShape(shape);
                    this.rebuildLayout();
                }
            ).bounds(delX, rowY + 2, delW, 20).build();
            this.addRenderableWidget(delBtn);

            this.rows.add(new RowDisplay(left, rowY, toggleX - left - 6, rightX, shape));
        }

        // Footer buttons
        int footerY = this.height - 26;
        int btnW = 112;
        int gap = 8;
        int totalW = btnW * 3 + gap * 2;
        int startX = (this.width - totalW) / 2;

        this.addRenderableWidget(Button.builder(
            Component.translatableWithFallback("world_overlays.gui.shapes.add", "+ Add Shape"),
            b -> {
                Vec3 pos = Vec3.ZERO;
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    pos = mc.player.position();
                }
                ShapeConfig created = ShapeConfig.createDefault(ShapeType.DESPAWN_SPHERE, pos);
                created.name = Component.translatableWithFallback(
                    created.type.translationKey(),
                    created.type.defaultDisplayName()
                ).getString();
                if (this.minecraft != null) {
                    this.minecraft.gui.setScreen(new ShapeEditScreen(this, created, true));
                }
            }
        ).bounds(startX, footerY, btnW, 20).build());

        this.addRenderableWidget(Button.builder(
            Component.translatableWithFallback("world_overlays.gui.open_config", "Overlay Config"),
            b -> {
                if (this.minecraft != null) {
                    this.minecraft.gui.setScreen(RGConfigScreen.openNamespace(this, WorldOverlays.MODID));
                }
            }
        ).bounds(startX + btnW + gap, footerY, btnW, 20).build());

        this.addRenderableWidget(Button.builder(
            CommonComponents.GUI_DONE,
            b -> this.onClose()
        ).bounds(startX + (btnW + gap) * 2, footerY, btnW, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && this.maxScroll > 0) {
            this.scrollOffset = Math.clamp(this.scrollOffset - (int) (scrollY * ROW_HEIGHT), 0, this.maxScroll);
            this.rebuildLayout();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xCC10151E);
        graphics.fill(0, 0, this.width, HEADER_HEIGHT, 0xEE18202D);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height, 0xEE18202D);
        graphics.fill(0, HEADER_HEIGHT, this.width, HEADER_HEIGHT + 1, 0xFF334155);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height - FOOTER_HEIGHT + 1, 0xFF334155);

        graphics.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, 13, 0xFFF1F5F9, true);

        if (this.rows.isEmpty()) {
            Component empty = Component.translatableWithFallback(
                "world_overlays.gui.shapes.empty",
                "No 3D shapes configured. Click '+ Add Shape' to create one."
            );
            graphics.text(this.font, empty, (this.width - this.font.width(empty)) / 2, HEADER_HEIGHT + 28, 0xFF94A3B8, false);
        } else {
            for (RowDisplay row : this.rows) {
                graphics.fill(row.x, row.y, row.rightX, row.y + ROW_HEIGHT - 2, 0x661E293B);
                // Color swatch
                int swatchColor = 0xFF000000 | (row.shape.argbColor() & 0x00FFFFFF);
                graphics.fill(row.x + 4, row.y + 5, row.x + 18, row.y + 19, 0xFFCBD5E1);
                graphics.fill(row.x + 5, row.y + 6, row.x + 17, row.y + 18, swatchColor);

                String typeLabel = Component.translatableWithFallback(
                    row.shape.type.translationKey(),
                    row.shape.type.defaultDisplayName()
                ).getString();
                String renderTypeLabel = Component.translatableWithFallback(
                    row.shape.renderType.translationKey(),
                    row.shape.renderType.defaultDisplayName()
                ).getString();
                String displayName = localizeShapeName(row.shape, typeLabel);
                String rawTitle = displayName.equals(typeLabel)
                    ? displayName
                    : displayName + " [" + typeLabel + "]";
                int maxTextWidth = Math.max(40, row.width - 26);
                String summary = trimToWidth(rawTitle, maxTextWidth);
                graphics.text(this.font, summary, row.x + 24, row.y + 4, 0xFFF1F5F9, false);

                String snappedLabel = Component.translatableWithFallback(
                    "world_overlays.gui.shapes.snapped_to_player",
                    "Snapped to Player"
                ).getString();
                String coords = row.shape.snapToPlayer
                    ? snappedLabel + " | " + renderTypeLabel
                    : String.format("(%.1f, %.1f, %.1f) r=%.1f | %s",
                        row.shape.centerX, row.shape.centerY, row.shape.centerZ,
                        row.shape.radiusX, renderTypeLabel);
                graphics.text(this.font, trimToWidth(coords, maxTextWidth), row.x + 24, row.y + 14, 0xFF94A3B8, false);
            }
        }

        if (this.maxScroll > 0) {
            int trackTop = HEADER_HEIGHT + 6;
            int trackBottom = this.height - FOOTER_HEIGHT - 6;
            int trackH = Math.max(16, trackBottom - trackTop);
            int thumbH = Math.max(16, trackH * trackH / (trackH + this.maxScroll));
            int thumbY = trackTop + (trackH - thumbH) * this.scrollOffset / this.maxScroll;
            graphics.fill(this.scrollTrackRight, trackTop, this.scrollTrackRight + 3, trackBottom, 0x55334155);
            graphics.fill(this.scrollTrackRight, thumbY, this.scrollTrackRight + 3, thumbY + thumbH, 0xCC94A3B8);
        }

        super.extractRenderState(graphics);
    }

    private static String localizeShapeName(ShapeConfig shape, String typeLabel) {
        String raw = shape.name == null ? "" : shape.name;
        if (raw.equals(shape.type.defaultDisplayName())) {
            return typeLabel;
        }
        String enDefaultPrefix = shape.type.defaultDisplayName() + " Copy";
        if (raw.startsWith(enDefaultPrefix)) {
            String suffix = Component.translatableWithFallback(
                "world_overlays.gui.shapes.copy_suffix",
                " Copy"
            ).getString();
            String tail = raw.substring(shape.type.defaultDisplayName().length()).replace(" Copy", suffix);
            return typeLabel + tail;
        }
        return raw;
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisW = this.font.width(ellipsis);
        if (maxWidth <= ellipsisW) {
            return "";
        }
        return this.font.plainSubstrByWidth(text, maxWidth - ellipsisW) + ellipsis;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private record RowDisplay(int x, int y, int width, int rightX, ShapeConfig shape) {
    }
}
