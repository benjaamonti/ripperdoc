//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.gametest.compat;

import com.benjaamonti.ripperdoc.Ripperdoc;
import java.lang.annotation.ElementType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

// Finds every class marked with GameTestHolder and registers each of its GameTest methods as a test
// function and a test, named "<class>.<method>" in lower case as in 1.21.1. Tests that shared a batch
// share an environment, so they still run together and apart from the others.
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class GameTestRegistration {
    private record Found(Identifier id, Method method, GameTest test, Identifier structure) {}

    private static List<Found> found;

    private GameTestRegistration() {}

    private static synchronized List<Found> tests() {
        if (found != null) return found;
        List<Found> list = new ArrayList<>();
        ModList.get().getAllScanData().forEach(scan -> scan.getAnnotatedBy(GameTestHolder.class, ElementType.TYPE).forEach(data -> {
            Class<?> type;
            try {
                type = Class.forName(data.clazz().getClassName(), true, GameTestRegistration.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Can't load test class " + data.clazz().getClassName(), e);
            }
            GameTestHolder holder = type.getAnnotation(GameTestHolder.class);
            PrefixGameTestTemplate prefix = type.getAnnotation(PrefixGameTestTemplate.class);
            String className = type.getSimpleName().toLowerCase(Locale.ROOT);
            for (Method method : type.getDeclaredMethods()) {
                GameTest test = method.getAnnotation(GameTest.class);
                if (test == null) continue;
                if (!Modifier.isStatic(method.getModifiers())) throw new IllegalStateException(method + " must be static");
                String name = className + "." + method.getName().toLowerCase(Locale.ROOT);
                String template = test.template().isEmpty() ? name : test.template();
                if (prefix == null || prefix.value()) template = className + "." + template;
                method.setAccessible(true);
                list.add(new Found(Identifier.fromNamespaceAndPath(holder.value(), name), method, test,
                        Identifier.fromNamespaceAndPath(holder.value(), template)));
            }
        }));
        list.sort(Comparator.comparing(f -> f.id().toString()));
        found = List.copyOf(list);
        return found;
    }

    private static Consumer<GameTestHelper> run(Method method) {
        return helper -> {
            loadAround(helper);
            try {
                method.invoke(null, helper);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException runtime) throw runtime;
                if (e.getCause() instanceof Error error) throw error;
                throw new RuntimeException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    // In 1.21.1 tests are laid out next to the world spawn, whose chunks stay loaded, so whatever a test
    // puts a few blocks outside its area still ticks, and mock players, who stand at the spawn, see what
    // drops around them. Here only the tests' own chunks are loaded. So the chunks around each test are
    // kept loaded while its batch runs (the runner lets go of forced chunks when a batch ends), and the
    // spawn's for the whole run, from before the first test.
    private static final TicketType SPAWN = new TicketType(0L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);

    @SubscribeEvent
    public static void registerSpawnTicket(RegisterEvent event) {
        event.register(Registries.TICKET_TYPE, registry -> registry.register(Ripperdoc.id("test_spawn"), SPAWN));
    }

    private static ChunkPos loadedSpawn;

    // The test server picks the spawn when it lays the tests out, a few ticks before the first one runs.
    @SubscribeEvent
    public static void loadSpawn(ServerTickEvent.Post event) {
        if (!(event.getServer() instanceof GameTestServer)) return;
        ServerLevel level = event.getServer().overworld();
        ChunkPos spawn = ChunkPos.containing(level.getRespawnData().pos());
        if (spawn.equals(loadedSpawn)) return;
        level.getChunkSource().addTicketWithRadius(SPAWN, spawn, 4);
        loadedSpawn = spawn;
    }

    private static void loadAround(GameTestHelper helper) {
        net.minecraft.world.phys.AABB area = helper.getBounds().inflate(24, 0, 24);
        for (int x = (int) Math.floor(area.minX) >> 4; x <= (int) Math.floor(area.maxX) >> 4; x++) {
            for (int z = (int) Math.floor(area.minZ) >> 4; z <= (int) Math.floor(area.maxZ) >> 4; z++) {
                helper.getLevel().setChunkForced(x, z, true);
            }
        }
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            for (Found test : tests()) registry.register(test.id(), run(test.method()));
        });
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        for (Found test : tests()) {
            Holder<TestEnvironmentDefinition<?>> environment = batches.computeIfAbsent(test.test().batch(),
                    batch -> event.registerEnvironment(Ripperdoc.id("batch/" + batch.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_")),
                            new TestEnvironmentDefinition.AllOf(List.of())));
            event.registerTest(test.id(), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, test.id()),
                    new TestData<>(environment, test.structure(), test.test().timeoutTicks(), 0, true)));
        }
    }
}
*///?}
