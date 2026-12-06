package com.example.autobuilder;

import com.example.autobuilder.modules.AutoBuilderModule;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class AutoBuilderAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("AutoBuild");

    @Override
    public void onInitialize() {
        LOG.info("Dang khoi tao AutoBuilder Addon...");
        Modules.get().add(new AutoBuilderModule());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.example.autobuilder";
    }
}
