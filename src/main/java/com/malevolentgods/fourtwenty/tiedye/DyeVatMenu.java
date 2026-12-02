package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.domain.tiedye.DyeVatRules;
import com.malevolentgods.fourtwenty.domain.tiedye.SquareFit;
import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.malevolentgods.fourtwenty.registry.ModBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * The Dye Vat (specs/018-tie-dye-shack FR-019b, research R9), the player's own tie-dye with no colony: a plain piece (Natural Hemp, a
 * natural rug or couch, a Fancy Bed, or 3 white wool for a shirt) and up to four terpene vials, one per colour slot, in any of the 8
 * patterns. Taking the result uses up the piece and one of each vial. Its slots hold things only while it's open, like a stonecutter's.
 */
public class DyeVatMenu extends AbstractContainerMenu {
    public static final int PLAIN = 0, VIALS = 1, RESULT = 5;

    private final ContainerLevelAccess access;
    private final Container inputs = new SimpleContainer(5) {
        @Override public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ResultContainer result = new ResultContainer();
    private final DataSlot pattern = DataSlot.standalone();

    public DyeVatMenu(int id, Inventory inventory) { this(id, inventory, ContainerLevelAccess.NULL); }

    public DyeVatMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModTieDye.DYE_VAT_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(inputs, PLAIN, 26, 62) {
            @Override public boolean mayPlace(@Nonnull ItemStack stack) { return plain(stack) != null; }
        });
        for (int k = 0; k < TieDyeRules.SLOTS; k++) {
            addSlot(new Slot(inputs, VIALS + k, 62 + k * 18, 62) {
                @Override public boolean mayPlace(@Nonnull ItemStack stack) { return code(stack) != null; }
            });
        }
        addSlot(new Slot(result, 0, 148, 62) {
            @Override public boolean mayPlace(@Nonnull ItemStack stack) { return false; }

            @Override public void onTake(@Nonnull Player player, @Nonnull ItemStack taken) {
                use();
                super.onTake(player, taken);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c + r * 9 + 9, 8 + c * 18, 118 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c, 8 + c * 18, 176));
        addDataSlot(pattern);
    }

    public int pattern() { return pattern.get(); }

    /** What a stack is to the vat as a plain piece, or null. */
    static DyeVatRules.Plain plain(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return DyeVatRules.plain(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), ModBlocks.SIDE_TABLE_WOODS);
    }

    /** A terpene vial's colour code, or null if the stack isn't one of the 80 colours. */
    static String code(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!key.getNamespace().equals("fourtwenty") || !key.getPath().startsWith("terpene_")) return null;
        String code = key.getPath().substring("terpene_".length());
        return Colourways.palette().contains(code) ? code : null;
    }

    /** The dyed thing a plain piece becomes. */
    static Item output(DyeVatRules.Plain plain) {
        return switch (plain.kind()) {
            case HEMP -> ModTieDye.HEMP_ITEM.get();
            case RUG -> ModTieDye.RUG_ITEM.get();
            case COUCH -> ModTieDye.COUCH_ITEM.get();
            case BED -> ModTieDye.BED_ITEMS.get(plain.wood()).get();
            case SHIRT -> ModTieDye.SHIRT.get();
            default -> null;
        };
    }

    /** The dyed thing the vat would give now, or empty. */
    private ItemStack preview() {
        DyeVatRules.Plain plain = plain(inputs.getItem(PLAIN));
        if (plain == null || inputs.getItem(PLAIN).getCount() < plain.count()) return ItemStack.EMPTY;
        List<String> codes = new ArrayList<>();
        for (int k = 0; k < TieDyeRules.SLOTS; k++) codes.add(code(inputs.getItem(VIALS + k)));
        TieDyeRules.Colourway colourway = DyeVatRules.colourway(codes, Colourways.palette());
        Item out = output(plain);
        if (colourway == null || out == null) return ItemStack.EMPTY;
        return ModTieDye.stack(out, new TieDye(pattern.get(), colourway.id(), SquareFit.MAX), 1);
    }

    @Override public void slotsChanged(@Nonnull Container container) {
        super.slotsChanged(container);
        result.setItem(0, preview());
        broadcastChanges();
    }

    /** Taking the result: the plain piece and one of each vial go into it. */
    private void use() {
        DyeVatRules.Plain plain = plain(inputs.getItem(PLAIN));
        inputs.removeItem(PLAIN, plain == null ? 1 : plain.count());
        for (int k = 0; k < TieDyeRules.SLOTS; k++) if (!inputs.getItem(VIALS + k).isEmpty()) inputs.removeItem(VIALS + k, 1);
        access.execute((level, pos) -> level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.2f));
        slotsChanged(inputs);
    }

    /** Buttons 0-7 pick the pattern. */
    @Override public boolean clickMenuButton(@Nonnull Player player, int id) {
        if (!TieDyeRules.validPattern(id)) return false;
        pattern.set(id);
        slotsChanged(inputs);
        return true;
    }

    @Override public @Nonnull ItemStack quickMoveStack(@Nonnull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int first = RESULT + 1, end = first + 36;
        if (index == RESULT) {
            // take as many as the inputs make
            if (!moveItemStackTo(stack, first, end, true)) return ItemStack.EMPTY;
            slot.onTake(player, copy);
            return copy;
        } else if (index < RESULT) {
            if (!moveItemStackTo(stack, first, end, false)) return ItemStack.EMPTY;
        } else if (plain(stack) != null) {
            if (!moveItemStackTo(stack, PLAIN, PLAIN + 1, false)) return ItemStack.EMPTY;
        } else if (code(stack) != null) {
            if (!moveItemStackTo(stack, VIALS, VIALS + TieDyeRules.SLOTS, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public void removed(@Nonnull Player player) {
        super.removed(player);
        result.removeItemNoUpdate(0);
        access.execute((level, pos) -> clearContainer(player, inputs));
    }

    @Override public boolean stillValid(@Nonnull Player player) { return stillValid(access, player, ModTieDye.DYE_VAT.get()); }
}
