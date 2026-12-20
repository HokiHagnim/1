package dev.bridge.cdgnuclear;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;

/** Resolves the configured fluid pairs lazily (after all mods registered their fluids). */
public final class FluidMapper {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile Map<Fluid, Fluid> map;
    private static volatile List<String> report = List.of();

    private FluidMapper() {}

    public static void invalidate() {
        map = null;
    }

    @Nullable
    public static Fluid target(Fluid in) {
        if (in instanceof FlowingFluid flowing) {
            in = flowing.getSource();
        }
        return current().get(in);
    }

    public static List<String> describe() {
        current();
        return report;
    }

    private static Map<Fluid, Fluid> current() {
        Map<Fluid, Fluid> m = map;
        if (m == null) {
            synchronized (FluidMapper.class) {
                m = map;
                if (m == null) {
                    m = build();
                    map = m;
                }
            }
        }
        return m;
    }

    private static Map<Fluid, Fluid> build() {
        Map<Fluid, Fluid> result = new HashMap<>();
        List<String> lines = new ArrayList<>();

        for (String spec : BridgeConfig.MAPPINGS.get()) {
            boolean both = spec.contains("<->");
            String[] parts = spec.split(both ? "<->" : "->");
            if (parts.length != 2) {
                lines.add("INVALID: " + spec);
                LOGGER.warn("[FluidBridge] Invalid mapping line: {}", spec);
                continue;
            }
            Fluid a = resolve(parts[0].trim());
            Fluid b = resolve(parts[1].trim());
            if (a == null || b == null) {
                lines.add("NOT FOUND: " + spec + (a == null ? "  (left side missing)" : "  (right side missing)"));
                LOGGER.warn("[FluidBridge] Could not resolve fluids for '{}' (left={}, right={})", spec, a, b);
                continue;
            }
            result.put(a, b);
            lines.add(id(a) + " -> " + id(b));
            if (both) {
                result.put(b, a);
                lines.add(id(b) + " -> " + id(a));
            }
        }
        report = lines;
        lines.forEach(l -> LOGGER.info("[FluidBridge] {}", l));
        return result;
    }

    @Nullable
    private static Fluid resolve(String text) {
        ResourceLocation rl = ResourceLocation.tryParse(text);
        if (rl == null) {
            return null;
        }
        String[] candidates = {
                rl.getPath(),
                rl.getPath() + "_source",
                "source_" + rl.getPath()
        };
        for (String path : candidates) {
            ResourceLocation candidate = ResourceLocation.fromNamespaceAndPath(rl.getNamespace(), path);
            Fluid f = BuiltInRegistries.FLUID.get(candidate);
            if (f != null && f != Fluids.EMPTY) {
                if (f instanceof FlowingFluid flowing) {
                    f = flowing.getSource();
                }
                return f;
            }
        }
        return null;
    }

    private static String id(Fluid f) {
        return String.valueOf(BuiltInRegistries.FLUID.getKey(f));
    }
}
