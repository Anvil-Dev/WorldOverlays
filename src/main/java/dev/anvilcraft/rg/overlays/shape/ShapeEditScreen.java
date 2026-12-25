package dev.anvilcraft.rg.overlays.shape;

import dev.anvilcraft.rg.api.client.RGColorUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Editor screen for configuring an individual {@link ShapeConfig}'s type, center,
 * dimensions, color (ARGB), render mode, and snap-to-player setting.
 */
public class ShapeEditScreen extends Screen {
    private static final int HEADER_HEIGHT = 34;
    private static final int FOOTER_HEIGHT = 34;

    private final @Nullable Screen parent;
    private final ShapeConfig target;
    private final boolean isNew;

    private String nameVal;
    private ShapeType typeVal;
    private ShapeRenderType renderTypeVal;
    private String centerXVal;
    private String centerYVal;
    private String centerZVal;
    private String radiusXVal;
    private String radiusYVal;
    private String radiusZVal;
    private String heightVal;
    private String minYVal;
    private String maxYVal;
    private String endXVal;
    private String endYVal;
    private String endZVal;
    private String colorVal;
    private boolean snapVal;

    private final List<FieldLabel> labels = new ArrayList<>();
    private int swatchX = 0;
    private int swatchY = 0;

    public ShapeEditScreen(@Nullable Screen parent, @NotNull ShapeConfig target, boolean isNew) {
        super(Component.translatableWithFallback(
            isNew ? "world_overlays.gui.shape_edit.title_new" : "world_overlays.gui.shape_edit.title_edit",
            isNew ? "Add 3D Shape" : "Edit 3D Shape"
        ));
        this.parent = parent;
        this.target = target;
        this.isNew = isNew;

        this.nameVal = target.name;
        this.typeVal = target.type != null ? target.type : ShapeType.DESPAWN_SPHERE;
        this.renderTypeVal = target.renderType != null ? target.renderType : ShapeRenderType.OUTER_EDGE;
        this.centerXVal = formatDouble(target.centerX);
        this.centerYVal = formatDouble(target.centerY);
        this.centerZVal = formatDouble(target.centerZ);
        this.radiusXVal = formatDouble(target.radiusX);
        this.radiusYVal = formatDouble(target.radiusY);
        this.radiusZVal = formatDouble(target.radiusZ);
        this.heightVal = Integer.toString(target.height);
        this.minYVal = Integer.toString(target.minY);
        this.maxYVal = Integer.toString(target.maxY);
        this.endXVal = formatDouble(target.endX);
        this.endYVal = formatDouble(target.endY);
        this.endZVal = formatDouble(target.endZ);
        this.colorVal = target.color != null ? target.color : this.typeVal.defaultColor();
        this.snapVal = target.snapToPlayer;
    }

    @Override
    protected void init() {
        this.rebuildFields();
    }

    private void rebuildFields() {
        this.clearWidgets();
        this.labels.clear();

        int contentW = Math.min(440, this.width - 32);
        int left = (this.width - contentW) / 2;
        int labelW = 120;
        int fieldX = left + labelW + 8;
        int fieldW = contentW - labelW - 8;
        int y = HEADER_HEIGHT + 10;
        int step = 24;

        // Name
        this.labels.add(new FieldLabel("Name", left, y + 5));
        EditBox nameBox = new EditBox(this.font, fieldX, y, fieldW, 18, Component.literal("Name"));
        nameBox.setMaxLength(64);
        nameBox.setValue(this.nameVal);
        nameBox.setResponder(v -> this.nameVal = v);
        this.addRenderableWidget(nameBox);
        y += step;

        // Shape Type cycler
        this.labels.add(new FieldLabel("Shape Type", left, y + 5));
        Component typeComp = Component.translatableWithFallback(this.typeVal.translationKey(), this.typeVal.defaultDisplayName());
        this.addRenderableWidget(Button.builder(typeComp, b -> {
            ShapeType next = this.typeVal.next();
            if (this.nameVal.equals(this.typeVal.defaultDisplayName())) {
                this.nameVal = next.defaultDisplayName();
            }
            this.typeVal = next;
            this.radiusXVal = formatDouble(next.defaultRadiusX());
            this.radiusYVal = formatDouble(next.defaultRadiusY());
            this.radiusZVal = formatDouble(next.defaultRadiusZ());
            this.heightVal = Integer.toString(next.defaultHeight());
            this.colorVal = next.defaultColor();
            this.rebuildFields();
        }).bounds(fieldX, y, fieldW, 18).build());
        y += step;

        // Render Type cycler
        this.labels.add(new FieldLabel("Render Mode", left, y + 5));
        Component rtComp = Component.translatableWithFallback(this.renderTypeVal.translationKey(), this.renderTypeVal.defaultDisplayName());
        this.addRenderableWidget(Button.builder(rtComp, b -> {
            this.renderTypeVal = this.renderTypeVal.next();
            this.rebuildFields();
        }).bounds(fieldX, y, fieldW, 18).build());
        y += step;

        // Center X / Y / Z + Set to Player button
        this.labels.add(new FieldLabel("Center (X / Y / Z)", left, y + 5));
        int setPlayerW = 62;
        int coordW = (fieldW - setPlayerW - 12) / 3;
        addCoordBox(fieldX, y, coordW, this.centerXVal, v -> this.centerXVal = v);
        addCoordBox(fieldX + coordW + 4, y, coordW, this.centerYVal, v -> this.centerYVal = v);
        addCoordBox(fieldX + (coordW + 4) * 2, y, coordW, this.centerZVal, v -> this.centerZVal = v);
        this.addRenderableWidget(Button.builder(Component.literal("Player"), b -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                Vec3 p = this.minecraft.player.position();
                this.centerXVal = formatDouble(Math.floor(p.x) + 0.5);
                this.centerYVal = formatDouble(Math.floor(p.y));
                this.centerZVal = formatDouble(Math.floor(p.z) + 0.5);
                this.rebuildFields();
            }
        }).bounds(fieldX + (coordW + 4) * 3, y, setPlayerW, 18).build());
        y += step;

        // Dimensions based on ShapeType
        if (this.typeVal.usesIndependentRadii()) {
            this.labels.add(new FieldLabel("Radii (X / Y / Z)", left, y + 5));
            int w3 = (fieldW - 8) / 3;
            addCoordBox(fieldX, y, w3, this.radiusXVal, v -> this.radiusXVal = v);
            addCoordBox(fieldX + w3 + 4, y, w3, this.radiusYVal, v -> this.radiusYVal = v);
            addCoordBox(fieldX + (w3 + 4) * 2, y, w3, this.radiusZVal, v -> this.radiusZVal = v);
            y += step;
        } else if (this.typeVal.usesEndPoint()) {
            this.labels.add(new FieldLabel("End (X / Y / Z)", left, y + 5));
            int w3 = (fieldW - 8) / 3;
            addCoordBox(fieldX, y, w3, this.endXVal, v -> this.endXVal = v);
            addCoordBox(fieldX + w3 + 4, y, w3, this.endYVal, v -> this.endYVal = v);
            addCoordBox(fieldX + (w3 + 4) * 2, y, w3, this.endZVal, v -> this.endZVal = v);
            y += step;
        } else if (!this.typeVal.isFixedPresetRadius()) {
            this.labels.add(new FieldLabel("Radius", left, y + 5));
            addCoordBox(fieldX, y, fieldW, this.radiusXVal, v -> this.radiusXVal = v);
            y += step;
        }

        if (this.typeVal.usesHeight()) {
            this.labels.add(new FieldLabel("Height", left, y + 5));
            addCoordBox(fieldX, y, fieldW, this.heightVal, v -> this.heightVal = v);
            y += step;
        }

        if (this.typeVal.usesYClip()) {
            this.labels.add(new FieldLabel("Clip Y (Min / Max)", left, y + 5));
            int w2 = (fieldW - 4) / 2;
            addCoordBox(fieldX, y, w2, this.minYVal, v -> this.minYVal = v);
            addCoordBox(fieldX + w2 + 4, y, w2, this.maxYVal, v -> this.maxYVal = v);
            y += step;
        }

        // Color (#AARRGGBB) + swatch
        this.labels.add(new FieldLabel("Color (#AARRGGBB)", left, y + 5));
        this.swatchX = fieldX + fieldW - 18;
        this.swatchY = y;
        EditBox colorBox = new EditBox(this.font, fieldX, y, fieldW - 24, 18, Component.literal("Color"));
        colorBox.setMaxLength(16);
        colorBox.setValue(this.colorVal);
        colorBox.setResponder(v -> this.colorVal = v);
        this.addRenderableWidget(colorBox);
        y += step;

        // Snap to player
        this.labels.add(new FieldLabel("Snap to Player", left, y + 5));
        this.addRenderableWidget(Button.builder(
            Component.literal(this.snapVal ? "ON" : "OFF")
                .withStyle(this.snapVal ? ChatFormatting.GREEN : ChatFormatting.RED),
            b -> {
                this.snapVal = !this.snapVal;
                this.rebuildFields();
            }
        ).bounds(fieldX, y, 80, 18).build());

        // Footer Save / Cancel
        int footerY = this.height - 26;
        int btnW = 100;
        int gap = 10;
        int startX = (this.width - (btnW * 2 + gap)) / 2;
        this.addRenderableWidget(Button.builder(
            CommonComponents.GUI_DONE,
            b -> this.saveAndClose()
        ).bounds(startX, footerY, btnW, 20).build());

        this.addRenderableWidget(Button.builder(
            CommonComponents.GUI_CANCEL,
            b -> this.onClose()
        ).bounds(startX + btnW + gap, footerY, btnW, 20).build());
    }

    private void addCoordBox(int x, int y, int width, String initial, java.util.function.Consumer<String> responder) {
        EditBox box = new EditBox(this.font, x, y, width, 18, Component.empty());
        box.setMaxLength(16);
        box.setValue(initial);
        box.setResponder(responder);
        this.addRenderableWidget(box);
    }

    private void saveAndClose() {
        this.target.name = this.nameVal.isBlank() ? this.typeVal.defaultDisplayName() : this.nameVal.trim();
        this.target.type = this.typeVal;
        this.target.renderType = this.renderTypeVal;
        this.target.centerX = parseDouble(this.centerXVal, this.target.centerX);
        this.target.centerY = parseDouble(this.centerYVal, this.target.centerY);
        this.target.centerZ = parseDouble(this.centerZVal, this.target.centerZ);
        this.target.radiusX = Math.max(0.5, parseDouble(this.radiusXVal, this.typeVal.defaultRadiusX()));
        this.target.radiusY = Math.max(0.5, parseDouble(this.radiusYVal, this.typeVal.defaultRadiusY()));
        this.target.radiusZ = Math.max(0.5, parseDouble(this.radiusZVal, this.typeVal.defaultRadiusZ()));
        this.target.height = Math.clamp(parseInt(this.heightVal, this.typeVal.defaultHeight()), 1, 128);
        this.target.minY = Math.clamp(parseInt(this.minYVal, -64), -256, 512);
        this.target.maxY = Math.clamp(parseInt(this.maxYVal, 320), -256, 512);
        this.target.endX = parseDouble(this.endXVal, this.target.endX);
        this.target.endY = parseDouble(this.endYVal, this.target.endY);
        this.target.endZ = parseDouble(this.endZVal, this.target.endZ);
        if (RGColorUtil.tryParseArgb(this.colorVal) != null) {
            this.target.color = this.colorVal.trim();
        }
        this.target.snapToPlayer = this.snapVal;

        if (this.isNew) {
            ShapeManager.getInstance().addShape(this.target);
        } else {
            ShapeManager.getInstance().invalidateCache(this.target);
            ShapeManager.getInstance().save();
        }
        this.onClose();
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xCC10151E);
        graphics.fill(0, 0, this.width, HEADER_HEIGHT, 0xEE18202D);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height, 0xEE18202D);
        graphics.fill(0, HEADER_HEIGHT, this.width, HEADER_HEIGHT + 1, 0xFF334155);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height - FOOTER_HEIGHT + 1, 0xFF334155);

        graphics.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, 12, 0xFFF1F5F9, true);

        for (FieldLabel lbl : this.labels) {
            graphics.text(this.font, lbl.text, lbl.x, lbl.y, 0xFFE2E8F0, false);
        }

        if (this.swatchX > 0) {
            int argb = RGColorUtil.parseArgb(this.colorVal, 0x90FF4444);
            graphics.fill(this.swatchX, this.swatchY, this.swatchX + 18, this.swatchY + 18, 0xFFCBD5E1);
            graphics.fill(this.swatchX + 1, this.swatchY + 1, this.swatchX + 17, this.swatchY + 17, 0xFF000000 | (argb & 0x00FFFFFF));
        }

        super.extractRenderState(graphics);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private static String formatDouble(double v) {
        if (Math.abs(v - Math.rint(v)) < 1.0E-4) {
            return Long.toString(Math.round(v));
        }
        return String.format("%.2f", v);
    }

    private static double parseDouble(String s, double fallback) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private record FieldLabel(String text, int x, int y) {
    }
}
