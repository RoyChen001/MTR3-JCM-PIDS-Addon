package fabric.com.jsblock.data;

import com.google.gson.JsonElement;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import net.minecraft.resources.ResourceLocation;

public class PIDSPreset {
    public ResourceLocation image;
    public Integer color;
    public String font;
    public boolean[] visibility;
    public boolean customTextPushArrival;
    public boolean showWeather;
    public boolean showClock;

    public PIDSPreset(ResourceLocation image, boolean customTextPushArrival, boolean showWeather, boolean showClock, boolean[] visibility, Integer color, String font, Int2IntArrayMap carLengthColorMap) {
        this.image = image;
        this.customTextPushArrival = customTextPushArrival;
        this.showWeather = showWeather;
        this.showClock = showClock;
        this.visibility = visibility;
        this.color = color;
        this.font = font;
    }

    public static PIDSPreset fromJson(JsonElement json) { return null; }
    public Integer getCarColor(int carLength) { return null; }
}
