package dev.chocoboy.create_circuits.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.annotation.ElementType;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Mod(CircuitsTestMod.MOD_ID)
public class CircuitsTestMod {

    public static final String MOD_ID = "create_circuits_tests";

    public CircuitsTestMod(IEventBus modEventBus, ModContainer container) {
        List<Method> tests = findTests(container);
        DeferredRegister<Consumer<GameTestHelper>> functions = DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);
        tests.forEach(test -> functions.register(name(test), () -> helper -> run(test, helper)));
        functions.register(modEventBus);
        modEventBus.addListener((RegisterGameTestsEvent event) -> registerTests(event, tests));
    }

    private static List<Method> findTests(ModContainer container) {
        return container.getModInfo().getOwningFile().getFile().getScanResult()
            .getAnnotatedBy(GameTest.class, ElementType.METHOD)
            .map(found -> found.clazz().getClassName()).distinct().sorted()
            .flatMap(CircuitsTestMod::testsIn).toList();
    }

    private static Stream<Method> testsIn(String className) {
        try {
            return Stream.of(Class.forName(className, false, CircuitsTestMod.class.getClassLoader()).getDeclaredMethods()).filter(method -> method.isAnnotationPresent(GameTest.class));
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void registerTests(RegisterGameTestsEvent event, List<Method> tests) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        for (Method test : tests) {
            GameTest settings = test.getAnnotation(GameTest.class);
            var batch = batches.computeIfAbsent(settings.batch().toLowerCase(Locale.ROOT), name -> event.registerEnvironment(id(name)));
            event.registerTest(id(name(test)), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name(test))),
                new TestData<>(batch, id("platform"), settings.timeoutTicks(), 0, true)));
        }
    }

    private static void run(Method test, GameTestHelper helper) {
        try {
            test.invoke(null, helper);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException cause) throw cause;
            if (e.getCause() instanceof Error cause) throw cause;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String name(Method test) {
        return (test.getDeclaringClass().getSimpleName() + "." + test.getName()).toLowerCase(Locale.ROOT);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
