package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.fabrication.StorageMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class StorageScreen extends MachineScreen<StorageMenu> {
    public StorageScreen(StorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 150);
    }
}
