package com.techoptimizer.detection;

import com.techoptimizer.api.TechMachineCategory;
import com.techoptimizer.api.TechModAdapter;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Built-in {@link TechModAdapter} implementations for major Minecraft tech mods.
 */
public final class BuiltInTechModAdapters {
    private BuiltInTechModAdapters() {}

    public static List<TechModAdapter> createAll() {
        return List.of(
            new CreateAdapter(),
            new MekanismAdapter(),
            new Ae2Adapter(),
            new RefinedStorageAdapter(),
            new ThermalAdapter(),
            new ImmersiveEngineeringAdapter(),
            new IndustrialForegoingAdapter(),
            new GregTechAdapter(),
            new ModernIndustrializationAdapter(),
            new PowahAdapter(),
            new EnderIoAdapter(),
            new PneumaticCraftAdapter(),
            new FluxNetworksAdapter(),
            new RfToolsAdapter()
        );
    }

    public static final class CreateAdapter extends AbstractTechModAdapter {
        public CreateAdapter() {
            super("create");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "fluid_pipe", "mechanical_pump", "spout", "hose_pulley", "item_drain")) {
                return TechMachineCategory.FLUID_PIPE;
            }
            if (containsAny(lowerName, "belt", "chute", "funnel", "arm", "brass_tunnel", "andesite_tunnel")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "shaft", "cogwheel", "gearbox", "clutch", "gearshift", "chain_drive", "gantry")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            if (containsAny(lowerName, "steam_engine", "water_wheel", "windmill", "hand_crank", "flywheel")) {
                return TechMachineCategory.GENERATOR;
            }
            if (containsAny(lowerName, "fluid_tank", "vault", "depot", "basin")) {
                return TechMachineCategory.STORAGE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class MekanismAdapter extends AbstractTechModAdapter {
        public MekanismAdapter() {
            super("mekanism", "mekanismgenerators", "mekanismtools");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "mechanical_pipe")) {
                return TechMachineCategory.FLUID_PIPE;
            }
            if (containsAny(lowerName, "logistical_transporter", "diversion_transporter", "restrictive_transporter")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "universal_cable", "pressurized_tube", "thermodynamic_conductor")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            if (containsAny(lowerName, "fission", "fusion", "turbine", "boiler", "induction", "sps", "evaporation")) {
                return TechMachineCategory.MULTIBLOCK;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class Ae2Adapter extends AbstractTechModAdapter {
        public Ae2Adapter() {
            super("ae2");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "cable_bus", "p2p", "interface", "export_bus", "import_bus")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "drive", "chest", "crafting_storage", "energy_cell")) {
                return TechMachineCategory.STORAGE;
            }
            if (containsAny(lowerName, "controller", "quantum", "spatial")) {
                return TechMachineCategory.MULTIBLOCK;
            }
            if (containsAny(lowerName, "inscriber", "charger", "molecular_assembler", "growth_accelerator")) {
                return TechMachineCategory.PROCESSING_MACHINE;
            }
            return super.classifyByName(lowerName);
        }

        @Override
        public boolean isCriticalVisualBlockEntity(BlockEntity blockEntity) {
            String name = resolveClassificationName(blockEntity);
            return name.contains("controller") || super.isCriticalVisualBlockEntity(blockEntity);
        }
    }

    public static final class RefinedStorageAdapter extends AbstractTechModAdapter {
        public RefinedStorageAdapter() {
            super("refinedstorage");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "cable", "importer", "exporter", "external_storage", "interface")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "disk_drive", "storage", "grid", "controller")) {
                return TechMachineCategory.STORAGE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class ThermalAdapter extends AbstractTechModAdapter {
        public ThermalAdapter() {
            super("thermal", "thermal_foundation", "thermal_expansion", "thermal_dynamics");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "fluid_duct")) {
                return TechMachineCategory.FLUID_PIPE;
            }
            if (containsAny(lowerName, "item_duct")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "energy_duct")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            if (containsAny(lowerName, "dynamo")) {
                return TechMachineCategory.GENERATOR;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class ImmersiveEngineeringAdapter extends AbstractTechModAdapter {
        public ImmersiveEngineeringAdapter() {
            super("immersiveengineering");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "crusher", "arc_furnace", "excavator", "refinery", "mixer", "squeezer", "fermenter", "metal_press", "assembler", "diesel_generator", "lightning_rod")) {
                return TechMachineCategory.MULTIBLOCK;
            }
            if (containsAny(lowerName, "conveyor")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "connector", "relay", "capacitor", "transformer")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class IndustrialForegoingAdapter extends AbstractTechModAdapter {
        public IndustrialForegoingAdapter() {
            super("industrialforegoing");
        }
    }

    public static final class GregTechAdapter extends AbstractTechModAdapter {
        public GregTechAdapter() {
            super("gtceu", "gregtech");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "multiblock", "blast_furnace", "cleanroom", "assembly_line", "fusion", "cracker")) {
                return TechMachineCategory.MULTIBLOCK;
            }
            if (containsAny(lowerName, "cable", "wire")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class ModernIndustrializationAdapter extends AbstractTechModAdapter {
        public ModernIndustrializationAdapter() {
            super("modern_industrialization");
        }
    }

    public static final class PowahAdapter extends AbstractTechModAdapter {
        public PowahAdapter() {
            super("powah");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "thermo", "magmator", "furnator", "solar", "reactor")) {
                return TechMachineCategory.GENERATOR;
            }
            if (containsAny(lowerName, "energy_cable")) {
                return TechMachineCategory.ENERGY_CABLE;
            }
            if (containsAny(lowerName, "ender_cell", "energy_cell", "ender_gate", "energizing_orb")) {
                return TechMachineCategory.STORAGE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class EnderIoAdapter extends AbstractTechModAdapter {
        public EnderIoAdapter() {
            super("enderio");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "conduit")) {
                return TechMachineCategory.ITEM_CONDUIT;
            }
            if (containsAny(lowerName, "capacitor_bank")) {
                return TechMachineCategory.STORAGE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class PneumaticCraftAdapter extends AbstractTechModAdapter {
        public PneumaticCraftAdapter() {
            super("pneumaticcraft");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "tube")) {
                return TechMachineCategory.FLUID_PIPE;
            }
            if (containsAny(lowerName, "compressor", "refinery", "thermopneumatic", "assembly")) {
                return TechMachineCategory.PROCESSING_MACHINE;
            }
            return super.classifyByName(lowerName);
        }
    }

    public static final class FluxNetworksAdapter extends AbstractTechModAdapter {
        public FluxNetworksAdapter() {
            super("fluxnetworks");
        }

        @Override
        protected TechMachineCategory classifyByName(String lowerName) {
            if (containsAny(lowerName, "storage")) {
                return TechMachineCategory.STORAGE;
            }
            return TechMachineCategory.ENERGY_CABLE;
        }
    }

    public static final class RfToolsAdapter extends AbstractTechModAdapter {
        public RfToolsAdapter() {
            super("rftoolsbase", "rftools", "rftoolsutility", "rftoolspower", "rftoolsbuilder", "rftoolsstorage", "rftoolscontrol");
        }
    }
}
