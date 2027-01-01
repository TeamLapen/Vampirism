package de.teamlapen.vampirism.client.gui.screens;

import de.teamlapen.faction.api.factions.skills.ISkill;
import de.teamlapen.faction.client.gui.GuiRenderer;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.common.world.blocks.WeaponTableBlock;
import de.teamlapen.vampirism.common.world.inventory.WeaponTableMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Gui for the weapon table. Only draws the background and the lava status
 */
public class WeaponTableScreen extends AbstractContainerScreen<WeaponTableMenu> {

    private static final int TANK_X = 10;
    private static final int TANK_Y = 15;
    private static final int TANK_WIDTH = 18;
    private static final int TANK_HEIGHT = 75;

    public static final Identifier BACKGROUND = VIdentifier.mod("textures/gui/container/weapon_table.png");
    private static final Identifier LAVA_TANK_SPRITE = VIdentifier.mod("container/weapon_table/lava_tank");
    private static final Identifier LAVA_TANK_SCALE_SPRITE = VIdentifier.mod("container/weapon_table/lava_tank_scale");
    private static final Identifier MISSING_LAVA_SPRITE = VIdentifier.mod("container/weapon_table/missing_lava");
    private static final Identifier ERROR_SPRITE = VIdentifier.mc("container/anvil/error");

    public WeaponTableScreen(@NotNull WeaponTableMenu inventorySlotsIn, @NotNull Inventory inventoryPlayer, @NotNull Component name) {
        super(inventorySlotsIn, inventoryPlayer, name, 196, 192);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);

        int i = this.leftPos;
        int j = (this.height - this.imageHeight) / 2;
        GuiRenderer.blit(graphics, BACKGROUND, i, j, this.imageWidth, this.imageHeight);

        this.extractLavaTank(graphics, i + TANK_X, j + TANK_Y);

        List<Holder<? extends ISkill<?>>> missingSkills = this.menu.missingSkills().orElse(List.of());
        if (!missingSkills.isEmpty()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ERROR_SPRITE, i + 110, j + 43, 28, 21);
        }
    }

    private void extractLavaTank(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LAVA_TANK_SPRITE, x, y, TANK_WIDTH, TANK_HEIGHT);
        int lavaHeight = Math.round((TANK_HEIGHT - 2) * this.menu.getLava() / (float) WeaponTableBlock.MAX_LAVA);
        if (lavaHeight > 0) {
            TextureAtlasSprite lava = this.minecraft.getModelManager().getFluidStateModelSet().get(Fluids.LAVA.defaultFluidState()).stillMaterial().sprite();
            int bottom = y + TANK_HEIGHT - 1;
            graphics.enableScissor(x + 1, bottom - lavaHeight, x + TANK_WIDTH - 1, bottom);
            for (int offset = 16; offset < lavaHeight + 16; offset += 16) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, lava, x + 1, bottom - offset, 16, 16);
            }
            graphics.disableScissor();
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LAVA_TANK_SCALE_SPRITE, x, y, TANK_WIDTH, TANK_HEIGHT);
        if (this.menu.getMissingLava() > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MISSING_LAVA_SPRITE, x, y, TANK_WIDTH, TANK_HEIGHT);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        List<Holder<? extends ISkill<?>>> missingSkills = this.menu.missingSkills().orElse(List.of());
        if (mouseX > i + 110 && mouseX < i + 110 + 28 && mouseY > j + 43 && mouseY < j + 43 + 21 && !missingSkills.isEmpty()) {
            List<Component> components = Stream.concat(Stream.of(Component.translatable("gui.vampirism.weapon_table.missing_skills").withStyle(ChatFormatting.RED)), missingSkills.stream().map(skill -> Component.literal("- ").append(skill.value().getName()).withStyle(ChatFormatting.RED))).collect(Collectors.toUnmodifiableList());
            graphics.setComponentTooltipForNextFrame(this.font, components, i + 110, j + 43);
        } else if (this.isHovering(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            List<Component> components = new ArrayList<>();
            components.add(Component.translatable("gui.vampirism.weapon_table.lava", this.menu.getLava(), WeaponTableBlock.MAX_LAVA));
            if (this.menu.getMissingLava() > 0) {
                components.add(Component.translatable("gui.vampirism.weapon_table.missing_lava", this.menu.getMissingLava()).withStyle(ChatFormatting.RED));
            }
            graphics.setComponentTooltipForNextFrame(this.font, components, mouseX, mouseY);
        } else {
            super.extractTooltip(graphics, mouseX, mouseY);
        }
    }
}
