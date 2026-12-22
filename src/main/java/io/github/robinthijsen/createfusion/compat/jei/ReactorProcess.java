package io.github.robinthijsen.createfusion.compat.jei;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** What a machine of this mod does, as shown in JEI. These are not data pack recipes. */
record ReactorProcess(ItemStack machine, List<ItemStack> items, List<FluidStack> fluids, ItemStack result,
                      FluidStack fluidResult, Component note) {}
