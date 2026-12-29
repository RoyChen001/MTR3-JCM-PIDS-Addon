package com.jspids;

import com.jspids.item.PIDSConfigToolItem;
import mtr.RegistryObject;
import net.minecraft.world.item.Item;

public interface JspidsItems {
    RegistryObject<Item> PIDS_CONFIG_TOOL = new RegistryObject<>(PIDSConfigToolItem::new);
}
