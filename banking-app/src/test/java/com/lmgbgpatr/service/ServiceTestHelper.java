package com.lmgbgpatr.service;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

/**
 * Test-only reflection helper that instantiates singleton services via their
 * private constructor and injects mock dependencies without requiring test-only
 * constructors in production classes.
 */
final class ServiceTestHelper {

    private ServiceTestHelper() {}

    static <T> T createWithMocks(Class<T> type, Map<String, Object> fields) {
        try {
            Constructor<T> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            T instance = ctor.newInstance();
            for (Map.Entry<String, Object> entry : fields.entrySet()) {
                Field field = type.getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.set(instance, entry.getValue());
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Failed to instantiate " + type.getSimpleName() + " for test", e);
        }
    }
}
