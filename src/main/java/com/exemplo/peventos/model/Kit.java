package com.exemplo.peventos.model;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public record Kit(String id, String name, Material icon, ItemStack[] items, ItemStack[] armor, ItemStack offhand) {
}
