package impl;
import framework.lang.Type;

import java.util.List;
import java.util.stream.Collectors;

public class FunctionType implements Type {

    private final Type returnType;
    private final List<Type> paramTypes;

    public FunctionType(Type returnType, List<Type> paramTypes) {
        this.returnType = returnType;
        this.paramTypes = paramTypes;
    }

    public Type getReturnType() {
        return returnType;
    }

    /**
     * 打印格式: R(T1,...,Tn)
     */
    @Override
    public String prettyPrint() {
        String params = paramTypes.stream()
                .map(Type::prettyPrint)
                .collect(Collectors.joining(","));
        return returnType.prettyPrint() + "(" + params + ")";
    }

    // 你也应该实现 equals 和 hashCode 用于 P4
}