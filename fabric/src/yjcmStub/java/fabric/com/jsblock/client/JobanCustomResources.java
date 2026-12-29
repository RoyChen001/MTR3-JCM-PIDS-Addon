package fabric.com.jsblock.client;

import fabric.com.jsblock.data.PIDSPreset;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.HashMap;

public class JobanCustomResources {
    public static final String CUSTOM_RESOURCES_ID = "joban_custom_resources";
    public static final String customResourcePath = "joban_custom_resources.json";
    public static HashMap<String, PIDSPreset> PIDSPresets = new HashMap<>();

    public static void reload(ResourceManager manager) {}
}
