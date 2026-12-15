package pl.lodz.p.io.backend.common;

import java.util.Map;
import java.util.Set;

public class NotImplementedException extends ApplicationException {
    public NotImplementedException() {
        super("Called method is not implemented.");
    }

    public NotImplementedException(Map<Class<?>, Set<String>> blockingClasses) {
        var sb = new StringBuilder("Called method is not implemented, as it requires implementation of given classes:");

        for (var clazz : blockingClasses.keySet()) {
            sb.append("\n- ");
            sb.append(clazz.getName());
            sb.append(": ");
            for (var methodName : blockingClasses.get(clazz)) {
                sb.append(methodName);
                sb.append(", ");
            }
        }

        super(sb.toString());
    }
}
