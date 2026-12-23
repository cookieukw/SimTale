package com.cookieukw.SimTale.tests;

import com.cookieukw.SimTale.config.SimTaleConfig;
import com.cookieukw.SimTale.config.SimTaleConfigManager;

/**
 * Tests for SimTaleConfig and SimTaleConfigManager.
 */
public final class ProximityConfigTests {

    private ProximityConfigTests() {
    }

    public static void run() {
        Assert.suite("SimTaleConfig default values", ProximityConfigTests::testDefaults);
        Assert.suite("SimTaleConfigManager get/set and persistence", ProximityConfigTests::testConfigPersistence);
    }

    private static void testDefaults() {
        SimTaleConfig cfg = new SimTaleConfig();
        Assert.isTrue(cfg.proximityEnabled, "proximityEnabled default should be true");
        Assert.isTrue(cfg.proximityChatEnabled, "proximityChatEnabled default should be true");
        Assert.equal(cfg.proximityNpcCooldownSeconds, 60, "proximityNpcCooldownSeconds default should be 60");
        Assert.equal(cfg.proximityPlayerCooldownSeconds, 15, "proximityPlayerCooldownSeconds default should be 15");
        Assert.floatEqual((float) cfg.proximityRadius, 4.5f, "proximityRadius default should be 4.5");
        Assert.isFalse(cfg.debugMode, "debugMode default should be false");
        Assert.isFalse(cfg.seasonalCostumesEnabled, "seasonalCostumesEnabled default should be false");
        Assert.floatEqual((float) cfg.hungerDecayMultiplier, 1.0f,
                "hungerDecayMultiplier default should preserve the original pacing");
        Assert.floatEqual((float) cfg.villageChestDepositChance, 0.30f,
                "villageChestDepositChance default should be 0.30");
        Assert.isTrue(cfg.villageSafeZoneEnabled, "villageSafeZoneEnabled default should be true");
        Assert.isTrue(cfg.villageRegenEnabled, "villageRegenEnabled default should be true");
        Assert.equal(cfg.immigrationServerLimit, 0, "immigration should default to housing-based capacity");
        Assert.isFalse(cfg.hostileMobsCanAttackNpcs,
                "hostileMobsCanAttackNpcs must default to false so only the Reaper can kill NPCs");
    }

    private static void testConfigPersistence() {
        SimTaleConfig initial = SimTaleConfigManager.getConfig();

        try {
            SimTaleConfig custom = new SimTaleConfig();
            custom.debugMode = true;
            custom.seasonalCostumesEnabled = true;
            custom.proximityEnabled = false;
            custom.proximityChatEnabled = false;
            custom.proximityNpcCooldownSeconds = 120;
            custom.proximityPlayerCooldownSeconds = 30;
            custom.proximityRadius = 6.0;
            custom.hungerDecayMultiplier = 10.0;
            custom.villageChestDepositChance = 0.75;
            custom.villageSafeZoneEnabled = false;
            custom.villageRegenEnabled = false;
            custom.immigrationServerLimit = 28;
            custom.hostileMobsCanAttackNpcs = true;

            SimTaleConfigManager.setConfig(custom);
            Assert.equal(SimTaleConfigManager.getConfig(), custom, "setConfig should update active config");
            Assert.isTrue(SimTaleConfigManager.getConfig().debugMode, "debugMode should be true");
            Assert.isTrue(SimTaleConfigManager.getConfig().seasonalCostumesEnabled, "seasonalCostumesEnabled should be true");
            Assert.isTrue(com.cookieukw.SimTale.core.SimLog.isDebug(), "SimLog.isDebug should be true");
            Assert.isFalse(SimTaleConfigManager.getConfig().proximityEnabled, "proximityEnabled should be false");
            Assert.isFalse(SimTaleConfigManager.getConfig().proximityChatEnabled, "proximityChatEnabled should be false");
            Assert.equal(SimTaleConfigManager.getConfig().proximityNpcCooldownSeconds, 120, "proximityNpcCooldownSeconds should be 120");
            Assert.equal(SimTaleConfigManager.getConfig().proximityPlayerCooldownSeconds, 30, "proximityPlayerCooldownSeconds should be 30");
            Assert.floatEqual((float) SimTaleConfigManager.getConfig().hungerDecayMultiplier, 10.0f,
                    "hungerDecayMultiplier should be 10.0");
            Assert.floatEqual((float) SimTaleConfigManager.getConfig().villageChestDepositChance, 0.75f,
                    "villageChestDepositChance should be 0.75");
            Assert.isFalse(SimTaleConfigManager.getConfig().villageSafeZoneEnabled,
                    "villageSafeZoneEnabled should be false");
            Assert.isFalse(SimTaleConfigManager.getConfig().villageRegenEnabled,
                    "villageRegenEnabled should be false");
            Assert.isTrue(SimTaleConfigManager.getConfig().hostileMobsCanAttackNpcs,
                    "hostileMobsCanAttackNpcs should be true");

            // Save to disk and reload
            SimTaleConfigManager.save();
            SimTaleConfigManager.load();

            SimTaleConfig loaded = SimTaleConfigManager.getConfig();
            Assert.isTrue(loaded.debugMode, "loaded debugMode should match saved");
            Assert.isTrue(loaded.seasonalCostumesEnabled, "loaded seasonalCostumesEnabled should match saved");
            Assert.isFalse(loaded.proximityEnabled, "loaded proximityEnabled should match saved");
            Assert.isFalse(loaded.proximityChatEnabled, "loaded proximityChatEnabled should match saved");
            Assert.equal(loaded.proximityNpcCooldownSeconds, 120, "loaded proximityNpcCooldownSeconds should match saved");
            Assert.equal(loaded.proximityPlayerCooldownSeconds, 30, "loaded proximityPlayerCooldownSeconds should match saved");
            Assert.floatEqual((float) loaded.proximityRadius, 6.0f, "loaded proximityRadius should match saved");
            Assert.floatEqual((float) loaded.hungerDecayMultiplier, 10.0f,
                    "loaded hungerDecayMultiplier should match saved");
            Assert.floatEqual((float) loaded.villageChestDepositChance, 0.75f,
                    "loaded villageChestDepositChance should match saved");
            Assert.isFalse(loaded.villageSafeZoneEnabled,
                    "loaded villageSafeZoneEnabled should match saved");
            Assert.isFalse(loaded.villageRegenEnabled,
                    "loaded villageRegenEnabled should match saved");
            Assert.equal(loaded.immigrationServerLimit, 28, "the optional immigration cap should persist");
            Assert.isTrue(loaded.hostileMobsCanAttackNpcs,
                    "loaded hostileMobsCanAttackNpcs should match saved");

            // Null safety
            SimTaleConfigManager.setConfig(null);
            Assert.equal(SimTaleConfigManager.getConfig(), loaded, "setConfig(null) should not replace config");
        } finally {
            // Restore initial config and save
            SimTaleConfigManager.setConfig(initial);
            SimTaleConfigManager.save();
        }
    }
}
