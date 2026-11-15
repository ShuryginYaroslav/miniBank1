package bank.application;

import bank.domain.Audited;
import bank.domain.RequiresRole;

import java.lang.reflect.Method;

public class AnnotationInspector {
    public void inspect(Class<?> type) {
        if (type == null) {
            throw new IllegalArgumentException("Type must not be null");
        }
        System.out.println(type.getName());
        System.out.println("Audited: " + type.isAnnotationPresent(Audited.class));
        for (Method method : type.getDeclaredMethods()) {
            System.out.println("Method: " + method.getName());
            RequiresRole role = method.getAnnotation(RequiresRole.class);
            if (role != null) {
                System.out.println(method.getName() + " -> " + role.value());
            }
        }
    }
}