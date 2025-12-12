package arnett.batteryvision;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.autoconfig.AutoConfig;

public class BatteryVisionModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        //this adds the mod menu to configure ALL the members of the client class
        return parent -> AutoConfig.getConfigScreen(BatteryVisionClient.class, parent).get();
    }
}
