package dev.bridge.cdgnuclear;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class BridgeConfig {
    private BridgeConfig() {}

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<List<? extends String>> MAPPINGS = B
            .comment(
                    "Fluid conversions done by the Fluid Bridge block (amount stays 1:1).",
                    "Format:  from_id<->to_id   (works in both directions)",
                    "     or  from_id->to_id    (one direction only)",
                    "If a fluid id is wrong, run  /fluidbridge dump  in game: it lists the real ids.",
                    "The mod also tries <id>_source and source_<id> automatically.",
                    "Example of an extra line:  createdieselgenerators:biodiesel->nuclearsq:diesel")
            .defineListAllowEmpty("mappings",
                    List.of(
                            "createdieselgenerators:crude_oil<->nuclearsq:crude_oil",
                            "createdieselgenerators:diesel<->nuclearsq:diesel"),
                    () -> "modid:fluid<->modid:fluid",
                    o -> o instanceof String);

    public static final ModConfigSpec.BooleanValue PULL_FROM_BACK = B
            .comment("If true the bridge also actively pulls fluid out of the block behind it",
                    "(needed for machine output ports/tanks that do not push by themselves).")
            .define("pullFromBack", true);

    public static final ModConfigSpec.IntValue TRANSFER_MB = B
            .comment("Max mB moved per operation (the bridge works every 2 ticks), so mB/t = value / 2.")
            .defineInRange("transferMb", 1000, 1, 100000);

    public static final ModConfigSpec SPEC = B.build();
}
