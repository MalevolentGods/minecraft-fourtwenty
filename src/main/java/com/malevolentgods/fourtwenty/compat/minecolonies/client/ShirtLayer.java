package com.malevolentgods.fourtwenty.compat.minecolonies.client;

import com.malevolentgods.fourtwenty.compat.minecolonies.tiedye.Shirts;
import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.malevolentgods.fourtwenty.tiedye.Colourways;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.minecolonies.api.client.render.modeltype.CitizenModel;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

/**
 * A colonist's tie-dyed shirt (specs/018-tie-dye-shack FR-016, research R7), drawn over their body and arms: the pattern's four slot
 * layers (tools/generate_tie_dye_furniture.py, laid out on the citizen skin), each tinted its colourway colour, a little proud of the
 * model so it sits on top of their clothes.
 */
public final class ShirtLayer extends RenderLayer<AbstractEntityCitizen, CitizenModel<AbstractEntityCitizen>> {
    private static final Map<Integer, TieDye> WORN = new HashMap<>();
    private static boolean installed;

    public ShirtLayer(RenderLayerParent<AbstractEntityCitizen, CitizenModel<AbstractEntityCitizen>> parent) {
        super(parent);
        install();
    }

    private static void install() {
        if (installed) return;
        installed = true;
        Shirts.clientHandler = p -> {
            if (p.shirt().isPresent()) WORN.put(p.entity(), p.shirt().get());
            else WORN.remove(p.entity());
        };
        Shirts.clientWears = WORN::containsKey;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> WORN.clear());
    }

    @Override
    public void render(@Nonnull PoseStack pose, @Nonnull MultiBufferSource buffers, int light, @Nonnull AbstractEntityCitizen citizen,
                       float limb, float amount, float partial, float age, float yaw, float pitch) {
        TieDye look = WORN.get(citizen.getId());
        if (look == null || citizen.isInvisible()) return;
        var model = getParentModel();
        String pattern = TieDyeRules.PATTERNS.get(look.pattern());
        for (int slot = 0; slot < TieDyeRules.SLOTS; slot++) {
            var texture = ResourceLocation.fromNamespaceAndPath("fourtwenty", "textures/entity/tie_dye_shirt/" + pattern + "_" + slot + ".png");
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            int colour = 0xFF000000 | Colourways.slotRgb(look.colourway(), slot);
            draw(model.body, pose, buffer, light, colour, 1.09f, 1.03f, 1.16f);
            draw(model.rightArm, pose, buffer, light, colour, 1.12f, 1.03f, 1.12f);
            draw(model.leftArm, pose, buffer, light, colour, 1.12f, 1.03f, 1.12f);
        }
    }

    /** Draws a part a little bigger than it is, then puts its size back. */
    private static void draw(ModelPart part, PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int colour, float x, float y, float z) {
        if (!part.visible) return;
        float sx = part.xScale, sy = part.yScale, sz = part.zScale;
        part.xScale = sx * x;
        part.yScale = sy * y;
        part.zScale = sz * z;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY, colour);
        part.xScale = sx;
        part.yScale = sy;
        part.zScale = sz;
    }
}
