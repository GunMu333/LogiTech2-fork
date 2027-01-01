package me.matl114.logitech.core.Registries;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import me.matl114.logitech.core.Machines.Abstracts.AbstractMachine;
import me.matl114.logitech.utils.AddUtils;
import me.matl114.logitech.utils.Debug;
import me.matl114.logitech.utils.MachineRecipeUtils;
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.MachineRecipe;
import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LogiTechStackSupport {
    private static final Set<String> LOGITECH_GENERATORS = new HashSet<>();
    private static final Set<String> LOGITECH_MACHINES = new HashSet<>();

    /**
     * 强制从堆叠机器/生成器列表移除的多方块机器.
     * 多方块机器依赖结构投影与多方块服务, 在堆叠机器内模拟会绕过结构校验,
     * 且其配方无法被正确转换. ID 黑名单统一维护在 RecipeSupporter.BLACKLIST_STACKMACHINE_IDS,
     * 此处仅复用并在注册时做一次兜底清理.
     */
    private static final Set<String> FORCED_EXCLUDE = RecipeSupporter.BLACKLIST_STACKMACHINE_IDS;

    static {
        // 物品ID经 AddUtils.idDecorator 装饰后带附属前缀(如 LOGITECH_), 必须统一装饰后才能被 getById 查到
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("BUG_WHOLESALE"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("PARADOX_WHOLESALE"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("BOOL_MG"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("REVERSE_GENERATOR"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("MAGIC_STONE"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("OVERWORLD_MINER"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("NETHER_MINER"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("END_MINER"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("DIMENSION_MINER"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("STONE_FACTORY"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("FINAL_STONE_MG"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("VIRTUAL_MINER"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("VIRTUAL_PLANT"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("MAGIC_PLANT"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("OVERWORLD_PLANT"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("NETHER_PLANT"));
        LOGITECH_GENERATORS.add(AddUtils.idDecorator("END_PLANT"));

        LOGITECH_MACHINES.add(AddUtils.idDecorator("SOLAR_REACTOR_SIMULATOR"));
        LOGITECH_MACHINES.add(AddUtils.idDecorator("VIRTUAL_KILLER"));
        LOGITECH_MACHINES.add(AddUtils.idDecorator("FINAL_VIRTUAL_KILLER"));
    }

    public static boolean isLogiTechGenerator(SlimefunItem item) {
        return item != null && LOGITECH_GENERATORS.contains(item.getId());
    }

    public static boolean isLogiTechMachine(SlimefunItem item) {
        return item != null && LOGITECH_MACHINES.contains(item.getId());
    }

    public static void registerLogiTechStackable(SlimefunItem item) {
        if (item == null) return;
        if (RecipeSupporter.isStackableExcluded(item)) return;

        String id = item.getId();
        if (LOGITECH_GENERATORS.contains(id)) {
            int energy = RecipeSupporter.tryGetMachineEnergy(item);
            RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
            RecipeSupporter.STACKMACHINE_LIST.remove(item);
            RecipeSupporter.STACKMGENERATOR_LIST.put(item, energy);
        } else if (LOGITECH_MACHINES.contains(id)) {
            int energy = RecipeSupporter.tryGetMachineEnergy(item);
            RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
            RecipeSupporter.STACKMACHINE_LIST.remove(item);
            RecipeSupporter.STACKMACHINE_LIST.put(item, energy);
        }
    }

    public static void registerAllLogiTechStackable() {
        Bukkit.getScheduler().runTaskLater(me.matl114.logitech.MyAddon.getInstance(), () -> {
            Debug.logger("开始注册 LogiTech 堆叠机器...");
            int generatorCount = 0;
            int machineCount = 0;

            // 先登记强制排除项, 之后的扫描/重扫/配置路径都会经由 isStackableExcluded 拦截
            int excludedCount = 0;
            for (String id : FORCED_EXCLUDE) {
                SlimefunItem item = SlimefunItem.getById(id);
                if (item != null) {
                    RecipeSupporter.BLACKLIST_STACKMACHINE.add(item);
                    RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
                    RecipeSupporter.STACKMACHINE_LIST.remove(item);
                    excludedCount++;
                    Debug.logger("[堆叠机器] 已排除: " + id);
                }
            }

            for (String id : LOGITECH_GENERATORS) {
                SlimefunItem item = SlimefunItem.getById(id);
                if (item != null && !RecipeSupporter.isStackableExcluded(item)) {
                    int energy = RecipeSupporter.tryGetMachineEnergy(item);
                    RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
                    RecipeSupporter.STACKMACHINE_LIST.remove(item);
                    RecipeSupporter.STACKMGENERATOR_LIST.put(item, energy);
                    generatorCount++;
                    Debug.logger("已注册堆叠生成器: " + id);
                }
            }

            for (String id : LOGITECH_MACHINES) {
                SlimefunItem item = SlimefunItem.getById(id);
                if (item != null && !LOGITECH_GENERATORS.contains(id) && !RecipeSupporter.isStackableExcluded(item)) {
                    int energy = RecipeSupporter.tryGetMachineEnergy(item);
                    RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
                    RecipeSupporter.STACKMACHINE_LIST.remove(item);
                    RecipeSupporter.STACKMACHINE_LIST.put(item, energy);
                    machineCount++;
                    Debug.debug("已注册堆叠机器: " + id);
                }
            }

            Debug.logger("[堆叠机器] LogiTech 注册完成: " + generatorCount + " 个生成器, " + machineCount + " 个机器, 排除 " + excludedCount + " 个");
            
            for (SlimefunItem item : io.github.thebusybiscuit.slimefun4.implementation.Slimefun.getRegistry().getEnabledSlimefunItems()) {
                // 黑名单与快捷机器(AbstractManual 及其子类)不参与堆叠
                if (RecipeSupporter.isStackableExcluded(item)) {
                    continue;
                }
                if (item instanceof AbstractMachine) {
                    try {
                        Method getMachineRecipesMethod = item.getClass().getMethod("getMachineRecipes");
                        Object result = getMachineRecipesMethod.invoke(item);
                        if (result instanceof List) {
                            List<MachineRecipe> recipes = (List<MachineRecipe>) result;
                            if (!recipes.isEmpty()) {
                                if (!RecipeSupporter.MACHINE_RECIPELIST.containsKey(item)) {
                                    List<MachineRecipe> resultRecipes = new ArrayList<>();
                                    for (MachineRecipe machineRecipe : recipes) {
                                        MachineRecipe res = MachineRecipeUtils.stackFromMachine(machineRecipe);
                                        resultRecipes.add(res);
                                    }
                                    RecipeSupporter.MACHINE_RECIPELIST.put(item, resultRecipes);
                                }
                                
                                int energy = RecipeSupporter.tryGetMachineEnergy(item);
                                RecipeSupporter.STACKMGENERATOR_LIST.remove(item);
                                RecipeSupporter.STACKMACHINE_LIST.remove(item);
                                RecipeSupporter.STACKMACHINE_LIST.put(item, energy);
                            }
                        }
                    } catch (Exception e) {
                        Debug.debug("堆叠机器反射扫描异常 " + item.getId() + ": " + e);
                    }
                }
            }
        }, 1);
    }
}